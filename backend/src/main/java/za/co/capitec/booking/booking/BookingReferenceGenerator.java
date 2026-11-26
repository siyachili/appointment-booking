package za.co.capitec.booking.booking;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Generates booking references such as {@code K7M2QX9P}.
 * Uses a cryptographically secure random source (references are hard to guess) and an alphabet
 * without look-alike characters (no 0/O, 1/I/L) so customers can read them out over the phone.
 * 32^8 ≈ 10^12 combinations; the database's UNIQUE constraint is the final safety net.
 */
@Component
public class BookingReferenceGenerator {

    private static final char[] ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789".toCharArray();
    private static final int LENGTH = 8;

    private final SecureRandom random = new SecureRandom();

    public String next() {
        StringBuilder reference = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            reference.append(ALPHABET[random.nextInt(ALPHABET.length)]);
        }
        return reference.toString();
    }
}
