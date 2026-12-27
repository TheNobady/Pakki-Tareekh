package pakki.promise;

import java.security.SecureRandom;
import java.util.Base64;

/** The secret part of a link. */
public final class Tokens {

    private static final SecureRandom RANDOM = new SecureRandom();

    private Tokens() {}

    /** 16 random bytes, so nobody can guess another person's link. */
    public static String next() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
