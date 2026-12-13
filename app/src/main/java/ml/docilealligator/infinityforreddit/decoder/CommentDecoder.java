package ml.docilealligator.infinityforreddit.decoder;

import android.content.SharedPreferences;
import androidx.annotation.Nullable;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils;

/**
 * Finds 8-bit binary, base64 and NATO phonetic spelling in comment and post Markdown and appends
 * the decoded text, as a marker line DecoderBlockParser turns into a card, below the paragraph it
 * appears in.
 *
 * <p>Each decoder is a pure function, string in and decoded string or null out, and is one entry
 * of {@link Kind}: what it looks for, which setting turns it on, and how many cards it may add.
 * The rules for which results get a card are in {@link #annotateUncached} and apply to all of them
 * alike, so a decoder is added by adding an entry, not another copy of the loop.
 */
public final class CommentDecoder {
    static final String MARKER_PREFIX = "{{decoded:";
    // Built from the labels, so a new decoder is recognised without a second list to keep in step.
    private static final Pattern MARKER = Pattern.compile(
            "^\\{\\{decoded:(" + Kind.labelAlternation() + "):([^}]*)\\}\\}$");

    private static final String[] SOCIAL_SITES = {
            "instagram.com",
            "tiktok.com",
            "onlyfans.com",
            "fansly.com",
            "simpcity.cr",
            "fapello.com",
            "boobpedia.com",
            "babepedia.com",
    };

    private static final Pattern WHITESPACE = Pattern.compile("\\s");
    private static final Pattern PARAGRAPH_BREAK = Pattern.compile("\\n[ \\t]*\\n");
    private static final Pattern BINARY_PATTERN = Pattern.compile("\\b(?:[01]{8}\\s*){2,}\\b");
    // What separates the words of NATO spelling, and the punctuation a word can have stuck to it.
    private static final Pattern NATO_SEPARATOR = Pattern.compile("[\\s,+/]+");
    private static final Pattern NATO_EDGE_PUNCTUATION = Pattern.compile("^[\"'(\\[]+|[.!?:;\"')\\]]+$");
    // A backslash before punctuation is Markdown, not text: "\_" shows as "_".
    private static final Pattern MARKDOWN_ESCAPE = Pattern.compile("\\\\(\\p{Punct})");
    // A run needs this many words, and at least this many of them letters. Words alone are not
    // enough: "one dog, two cats, three kids" is made of NATO digit words and is not a message.
    private static final int NATO_MIN_WORDS = 3;
    private static final int NATO_MIN_LETTERS = 2;
    private static final Map<String, String> NATO_ALPHABET = new HashMap<>();

    static {
        String[][] entries = {
                {"alpha", "A"}, {"alfa", "A"}, {"bravo", "B"}, {"charlie", "C"}, {"delta", "D"},
                {"echo", "E"}, {"foxtrot", "F"}, {"golf", "G"}, {"hotel", "H"}, {"india", "I"},
                {"juliet", "J"}, {"juliett", "J"}, {"kilo", "K"}, {"lima", "L"}, {"mike", "M"},
                {"november", "N"}, {"oscar", "O"}, {"papa", "P"}, {"quebec", "Q"}, {"romeo", "R"},
                {"sierra", "S"}, {"tango", "T"}, {"uniform", "U"}, {"victor", "V"},
                {"whiskey", "W"}, {"xray", "X"}, {"x-ray", "X"}, {"yankee", "Y"}, {"zulu", "Z"},
                {"zero", "0"}, {"one", "1"}, {"two", "2"}, {"three", "3"}, {"four", "4"},
                {"five", "5"}, {"six", "6"}, {"seven", "7"}, {"eight", "8"}, {"nine", "9"},
                {"space", " "}, {"stop", ". "}, {"dot", "."}, {"period", "."}, {"underscore", "_"},
                {"dash", "-"}, {"hyphen", "-"}, {".", "."}, {"_", "_"}, {"-", "-"},
        };
        for (String[] entry : entries) NATO_ALPHABET.put(entry[0], entry[1]);
    }
    // Sixteen or more base64 characters in groups of four, with the padding that closes it, not
    // part of a longer run of them: the lookbehind and lookahead are what keep it off the middle
    // of a URL or an ID.
    private static final Pattern BASE64_PATTERN = Pattern.compile(
            "(?<![A-Za-z0-9+/=])(?:[A-Za-z0-9+/]{4}){4,}"
                    + "(?:[A-Za-z0-9+/]{2}==|[A-Za-z0-9+/]{3}=)?(?![A-Za-z0-9+/=])");

    // Search terms: handles, then what is left of the text once its links are gone, then the
    // pieces of that between "and", "&", "+", "x", commas, semicolons and newlines.
    private static final Pattern HANDLE = Pattern.compile("(?:^|\\s)@([\\w.]{2,})");
    private static final Pattern URL = Pattern.compile("https?://\\S+");
    private static final Pattern TERM_SEPARATOR = Pattern.compile(
            "\\s+(?:and|&|\\+|x)\\s+|[,;\\n]", Pattern.CASE_INSENSITIVE);
    private static final Pattern TRAILING_SLASHES = Pattern.compile("/+$");
    private static final Pattern LINK_PREFIX = Pattern.compile("^.*/");
    private static final Pattern LABEL_PREFIX = Pattern.compile("^.*:\\s+");
    private static final Pattern LABEL_ONLY = Pattern.compile("^.*:$");
    private static final int MAX_TERMS = 4;

    private CommentDecoder() {
        // Prevent instantiation
    }

    // A comment is bound again every time it scrolls into view, and the scan is regex work over
    // the whole body, so the results of recent bodies are kept.
    private static final int CACHE_SIZE = 256;
    private static final Map<String, String> CACHE = Collections.synchronizedMap(
            new LinkedHashMap<String, String>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                    return size() > CACHE_SIZE;
                }
            });

    /**
     * Which decoders are on: the two settings, "Decode binary and base64" and "Decode NATO phonetic
     * alphabet". Read once where a screen is built and handed in, so a screen asks the settings
     * once, not once per comment.
     */
    public static final class Options {
        /** Everything on. */
        public static final Options ALL = new Options(true, true);

        final boolean binaryAndBase64;
        final boolean natoPhonetic;

        public Options(boolean binaryAndBase64, boolean natoPhonetic) {
            this.binaryAndBase64 = binaryAndBase64;
            this.natoPhonetic = natoPhonetic;
        }

        /** The two settings as they stand now. Both are on until switched off. */
        public static Options fromPreferences(SharedPreferences preferences) {
            return new Options(
                    preferences.getBoolean(SharedPreferencesUtils.DECODE_NATO_BINARY, true),
                    preferences.getBoolean(SharedPreferencesUtils.DECODE_NATO_PHONETIC, true));
        }

        /**
         * These options for the comments under a post whose own text is {@code postText}. A decoder
         * that made a card in the post's text is switched off for the comments, so the author's text is
         * not decoded again under every comment that repeats it. The two settings are judged apart:
         * a NATO card in the post does not stop a comment's binary from being decoded, nor the
         * other way round.
         */
        public Options forCommentsUnder(@Nullable String postText) {
            if (postText == null || postText.isEmpty()) return this;
            String annotated = annotate(postText, this);
            if (annotated == postText) return this;
            boolean postHasBinary = annotated.contains(MARKER_PREFIX + Kind.BINARY.label + ":")
                    || annotated.contains(MARKER_PREFIX + Kind.BASE64.label + ":");
            boolean postHasNato = annotated.contains(MARKER_PREFIX + Kind.NATO.label + ":");
            if (!postHasBinary && !postHasNato) return this;
            return new Options(binaryAndBase64 && !postHasBinary, natoPhonetic && !postHasNato);
        }

        boolean allows(Kind kind) {
            return kind.usesBinarySetting ? binaryAndBase64 : natoPhonetic;
        }

        // Part of the cache key: the same body decodes differently under different settings.
        private char cacheTag() {
            return (char) ('a' + (binaryAndBase64 ? 1 : 0) + (natoPhonetic ? 2 : 0));
        }
    }

    /**
     * The decoders, in the order they are tried in each paragraph. What they have in common, and so
     * is written once in {@link #annotateUncached}: they turn one paragraph into candidate texts, the
     * card label says which one it was, and a decoder may be a fallback for another.
     */
    enum Kind {
        BINARY("BIN", true, Integer.MAX_VALUE, null,
                paragraph -> matches(BINARY_PATTERN, paragraph, CommentDecoder::binaryToText)),
        // Only when binary found nothing in the paragraph, and then one card at most.
        BASE64("B64", true, 1, BINARY,
                paragraph -> matches(BASE64_PATTERN, paragraph, CommentDecoder::base64ToText)),
        // Independent of the other two: spelling out a name is not a fallback for anything.
        NATO("NATO", false, Integer.MAX_VALUE, null, CommentDecoder::natoRuns);

        final String label;
        // Which of the two settings turns this one on: binary and base64 share one.
        final boolean usesBinarySetting;
        final int maxCards;
        @Nullable
        final Kind fallbackFor;
        final Function<String, Iterable<String>> candidates;

        Kind(String label, boolean usesBinarySetting, int maxCards, @Nullable Kind fallbackFor,
             Function<String, Iterable<String>> candidates) {
            this.label = label;
            this.usesBinarySetting = usesBinarySetting;
            this.maxCards = maxCards;
            this.fallbackFor = fallbackFor;
            this.candidates = candidates;
        }

        static String labelAlternation() {
            StringBuilder labels = new StringBuilder();
            for (Kind kind : values()) {
                if (labels.length() > 0) labels.append('|');
                labels.append(kind.label);
            }
            return labels.toString();
        }
    }

    /**
     * The Markdown with decoded blocks added for every decoder, or the same string if nothing
     * decoded.
     */
    public static String annotate(String markdown) {
        return annotate(markdown, Options.ALL);
    }

    public static String annotate(String markdown, Options options) {
        if (markdown == null) return null;
        String key = options.cacheTag() + markdown;
        String cached = CACHE.get(key);
        if (cached != null) return cached;
        String result = annotateUncached(markdown, options);
        CACHE.put(key, result);
        return result;
    }

    /**
     * What a post or comment screen shows for {@code markdown}: decoded only under an NSFW post
     * (which Reddit marks for every post in an NSFW community) and only if a decoder is on.
     */
    public static String annotateIfEnabled(String markdown, boolean nsfw, Options options) {
        return nsfw && (options.binaryAndBase64 || options.natoPhonetic)
                ? annotate(markdown, options) : markdown;
    }

    /**
     * The rules for what gets a card:
     * <ul>
     * <li>Per paragraph, each decoder that is on is tried in the order of {@link Kind}, and adds at
     * most its {@code maxCards}. One that is a fallback for another is skipped when that one
     * rendered something: base64 only if binary found nothing.
     * <li>Per comment, a decoded text that has already been shown is not shown again, whichever
     * decoder or paragraph it came from: one set of what was shown, keyed on the text alone, for the
     * whole body.
     * </ul>
     */
    private static String annotateUncached(String markdown, Options options) {
        String[] paragraphs = PARAGRAPH_BREAK.split(markdown, -1);
        Set<String> seen = new HashSet<>();
        StringBuilder out = new StringBuilder(markdown.length());
        boolean changed = false;

        for (int i = 0; i < paragraphs.length; i++) {
            String paragraph = paragraphs[i];
            if (i > 0) out.append("\n\n");
            out.append(paragraph);

            Set<Kind> rendered = EnumSet.noneOf(Kind.class);
            for (Kind kind : Kind.values()) {
                if (!options.allows(kind) || (kind.fallbackFor != null && rendered.contains(kind.fallbackFor))) {
                    continue;
                }
                int cards = 0;
                // Explicit, so that the next candidate is not decoded once the last card is added.
                Iterator<String> candidates = kind.candidates.apply(paragraph).iterator();
                while (cards < kind.maxCards && candidates.hasNext()) {
                    if (insertDecoded(kind.label, candidates.next(), out, seen)) cards++;
                }
                if (cards > 0) rendered.add(kind);
            }
            changed |= !rendered.isEmpty();
        }
        return changed ? out.toString() : markdown;
    }

    /** Every match of {@code pattern} in {@code text}, decoded by {@code decode}, found as asked for. */
    private static Iterable<String> matches(Pattern pattern, String text, Function<String, String> decode) {
        return () -> new Iterator<String>() {
            private final Matcher matcher = pattern.matcher(text);
            private boolean ready = false;
            private boolean more = false;

            @Override
            public boolean hasNext() {
                if (!ready) {
                    more = matcher.find();
                    ready = true;
                }
                return more;
            }

            @Override
            public String next() {
                if (!hasNext()) throw new java.util.NoSuchElementException();
                ready = false;
                return decode.apply(matcher.group());
            }
        };
    }

    /**
     * The messages spelled out in NATO words in {@code paragraph}: each unbroken run of them that is
     * long enough and has enough letters in it to be one. A paragraph can hold several, with other
     * words between.
     */
    static List<String> natoRuns(String paragraph) {
        List<String> runs = new ArrayList<>();
        StringBuilder run = new StringBuilder();
        int words = 0;
        int letters = 0;
        String text = MARKDOWN_ESCAPE.matcher(paragraph).replaceAll("$1");
        for (String token : NATO_SEPARATOR.split(text.toLowerCase(Locale.ROOT))) {
            String decoded = natoWord(token);
            if (decoded != null) {
                run.append(decoded);
                words++;
                if (Character.isLetter(decoded.charAt(0))) letters++;
                continue;
            }
            addNatoRun(runs, run, words, letters);
            run.setLength(0);
            words = 0;
            letters = 0;
        }
        addNatoRun(runs, run, words, letters);
        return runs;
    }

    private static void addNatoRun(List<String> runs, StringBuilder run, int words, int letters) {
        if (words >= NATO_MIN_WORDS && letters >= NATO_MIN_LETTERS) {
            runs.add(run.toString().trim());
        }
    }

    // The character a word stands for, or null for any other word. Punctuation stuck to the edge of
    // a word ("Alpha," "(bravo)") is not part of it, unless the word is nothing but that.
    @Nullable
    private static String natoWord(String token) {
        String word = NATO_ALPHABET.get(token);
        if (word != null) return word;
        String stripped = NATO_EDGE_PUNCTUATION.matcher(token).replaceAll("");
        return stripped.isEmpty() ? null : NATO_ALPHABET.get(stripped);
    }

    static String binaryToText(String bits) {
        String clean = WHITESPACE.matcher(bits).replaceAll("");
        if (clean.length() % 8 != 0) return null;
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < clean.length(); i += 8) {
            int c = Integer.parseInt(clean.substring(i, i + 8), 2);
            if ((c < 32 && c != 9 && c != 10 && c != 13) || c > 126) return null;
            result.append((char) c);
        }
        return result.toString();
    }

    /**
     * The text a base64 string holds, or null if it holds none: the bytes must be valid UTF-8, and
     * the text free of control characters other than tab, line feed and carriage return. Without
     * those checks ordinary long words and IDs, which are made of the same characters, "decode".
     */
    static String base64ToText(String base64) {
        byte[] bytes = decodeBase64(base64);
        if (bytes == null) return null;
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException ex) {
            return null;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isISOControl(c) && c != '\t' && c != '\n' && c != '\r') return null;
        }
        return text;
    }

    // Done by hand: java.util.Base64 needs API 26 and android.util.Base64 does not run in a plain
    // unit test. The input is what the BASE64 pattern matched, so it is whole groups of four.
    private static byte[] decodeBase64(String s) {
        int padding = s.endsWith("==") ? 2 : s.endsWith("=") ? 1 : 0;
        int length = s.length() - padding;
        if (s.length() % 4 != 0) return null;
        byte[] out = new byte[length * 6 / 8];
        int buffer = 0;
        int bits = 0;
        int o = 0;
        for (int i = 0; i < length; i++) {
            int value = base64Value(s.charAt(i));
            if (value < 0) return null;
            buffer = (buffer << 6) | value;
            bits += 6;
            if (bits >= 8) {
                bits -= 8;
                out[o++] = (byte) (buffer >> bits);
                buffer &= (1 << bits) - 1;
            }
        }
        return out;
    }

    private static int base64Value(char c) {
        if (c >= 'A' && c <= 'Z') return c - 'A';
        if (c >= 'a' && c <= 'z') return c - 'a' + 26;
        if (c >= '0' && c <= '9') return c - '0' + 52;
        if (c == '+') return 62;
        if (c == '/') return 63;
        return -1;
    }

    /**
     * Adds a card for {@code decoded} after what {@code after} holds so far, unless it is empty or
     * its text has already been shown in this comment. Returns whether it added one.
     *
     * @param type    the label on the card, {@code BIN} or {@code B64}
     * @param seen    the texts already shown in the comment, shared by all its paragraphs
     */
    private static boolean insertDecoded(String type, String decoded, StringBuilder after, Set<String> seen) {
        if (decoded == null) return false;
        decoded = decoded.trim();
        if (decoded.isEmpty() || !seen.add(decoded)) return false;
        after.append("\n\n").append(MARKER_PREFIX).append(type).append(':').append(encode(decoded)).append("}}");
        return true;
    }

    /**
     * Returns {label, decoded text} if the line is a marker annotate added, else null.
     */
    public static String[] parseMarker(String line) {
        if (line == null || !line.startsWith(MARKER_PREFIX)) return null;
        Matcher matcher = MARKER.matcher(line.trim());
        if (!matcher.matches()) return null;
        try {
            return new String[]{matcher.group(1), URLDecoder.decode(matcher.group(2), "UTF-8")};
        } catch (UnsupportedEncodingException | IllegalArgumentException ex) {
            return null;
        }
    }

    /**
     * What the search buttons look for, so they do not search the whole decoded text: its
     * {@code @handles} if it has any, otherwise what is left of it without its links, split
     * where it lists several names. At most four, and the whole text if nothing else is left.
     */
    public static List<String> extractSearchTerms(String text) {
        String trimmed = text.trim();
        Set<String> terms = new LinkedHashSet<>();

        Matcher handles = HANDLE.matcher(trimmed);
        while (handles.find()) {
            terms.add(handles.group(1));
        }

        if (terms.isEmpty()) {
            String rest = URL.matcher(trimmed).replaceAll("").trim();
            // A label left behind by its link ("TikTok and IG: https://...") is not a name.
            if (rest.isEmpty() || rest.equals(trimmed) || LABEL_ONLY.matcher(rest).matches()) {
                // No links to drop: take what follows the last slash and any leading label.
                rest = TRAILING_SLASHES.matcher(trimmed).replaceFirst("");
                rest = LINK_PREFIX.matcher(rest).replaceFirst("");
                rest = LABEL_PREFIX.matcher(rest).replaceFirst("").trim();
                if (rest.isEmpty()) rest = trimmed;
            }
            for (String piece : TERM_SEPARATOR.split(rest)) {
                piece = piece.trim();
                if (!piece.isEmpty()) terms.add(piece);
            }
        }

        List<String> result = new ArrayList<>(terms);
        if (result.size() > MAX_TERMS) result = new ArrayList<>(result.subList(0, MAX_TERMS));
        if (result.isEmpty()) result.add(trimmed);
        return result;
    }

    // XenForo re-runs the query from q= when the search ID in the path isn't one
    // it has stored for you, so a dummy ID works.
    public static String simpCityUrl(String query, boolean titleOnly) {
        return "https://simpcity.cr/search/1/?q=" + encode(query)
                + (titleOnly ? "&c%5Btitle_only%5D=1" : "") + "&o=relevance";
    }

    public static String socialSearchUrl(String query) {
        StringBuilder sites = new StringBuilder();
        for (String site : SOCIAL_SITES) {
            if (sites.length() > 0) sites.append(" OR ");
            sites.append("site:").append(site);
        }
        return "https://www.google.com/search?q=" + encode(query + " (" + sites + ")");
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
