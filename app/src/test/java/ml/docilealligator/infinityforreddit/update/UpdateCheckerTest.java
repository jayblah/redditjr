package ml.docilealligator.infinityforreddit.update;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UpdateCheckerTest {
    @Test
    public void newerTagIsGreater() {
        assertTrue(UpdateChecker.compareVersions("v8.3.3.9.1.2", "8.3.3.9.1.1") > 0);
    }

    // The versioning moved from the six-part 8.3.3.9.1.NN to major.minor.patch at 9.0.0. The
    // updater compares part by part, so the short form has to outrank every long one or nobody on
    // the old numbers would be offered it.
    @Test
    public void shortVersionsOutrankTheOldSixPartOnes() {
        assertTrue(UpdateChecker.compareVersions("v9.0.0", "8.3.3.9.1.67") > 0);
        assertTrue(UpdateChecker.compareVersions("9.0.1", "9.0.0") > 0);
        assertTrue(UpdateChecker.compareVersions("9.1.0", "9.0.12") > 0);
        assertTrue(UpdateChecker.compareVersions("9.0.0", "9.0.0-beta.1") > 0);
    }

    @Test
    public void suffixIsIgnored() {
        assertEquals(0, UpdateChecker.compareVersions("v8.3.3.9.1.1", "8.3.3.9.1.1-debug"));
    }

    @Test
    public void preReleaseRanksBelowItsFullVersion() {
        assertTrue(UpdateChecker.compareVersions("8.3.3.9.1.8", "8.3.3.9.1.8-beta.1") > 0);
        assertTrue(UpdateChecker.compareVersions("8.3.3.9.1.8-beta.2", "8.3.3.9.1.8-beta.1") > 0);
        assertTrue(UpdateChecker.compareVersions("8.3.3.9.1.8-beta.10", "8.3.3.9.1.8-beta.9") > 0);
        assertTrue(UpdateChecker.compareVersions("8.3.3.9.1.9-beta.1", "8.3.3.9.1.8") > 0);
    }

    @Test
    public void missingPartsCountAsZero() {
        assertEquals(0, UpdateChecker.compareVersions("8.3.3.9.1", "8.3.3.9.1.0"));
        assertTrue(UpdateChecker.compareVersions("8.3.3.10", "8.3.3.9.1.1") > 0);
    }
}
