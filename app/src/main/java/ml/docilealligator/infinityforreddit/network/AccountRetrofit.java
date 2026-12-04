package ml.docilealligator.infinityforreddit.network;

import java.util.concurrent.TimeUnit;
import okhttp3.Authenticator;
import okhttp3.ConnectionPool;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;

/** A Retrofit for acting as an account other than the one in use. */
public final class AccountRetrofit {

    private AccountRetrofit() {
    }

    /**
     * [oauthRetrofit] with [authenticator] in place of its own, which refreshes a different
     * account's token.
     *
     * Built from the client it already has, so the proxy setting, the User-Agent and the timeouts
     * apply here as everywhere else. The connection pool is the exception: it keeps nothing, so a
     * connection opened as this account is closed the moment it is idle and cannot be reused by
     * another.
     */
    public static Retrofit withAuthenticator(Retrofit oauthRetrofit, Authenticator authenticator) {
        OkHttpClient client = ((OkHttpClient) oauthRetrofit.callFactory()).newBuilder()
                .authenticator(authenticator)
                .connectionPool(new ConnectionPool(0, 1, TimeUnit.NANOSECONDS))
                .build();
        return oauthRetrofit.newBuilder().client(client).build();
    }
}
