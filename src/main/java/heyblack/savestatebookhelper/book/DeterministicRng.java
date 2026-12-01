package heyblack.savestatebookhelper.book;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Cross-JVM deterministic pseudo-random number generator backed by SHA-256 seeding
 * and Xoshiro256**. Produces identical sequences across Java 8, 17, 21, and 25.
 */
public final class DeterministicRng {
    private static final long FALLBACK_SEED = 0x9E3779B97F4A7C15L;

    private long s0;
    private long s1;
    private long s2;
    private long s3;

    public DeterministicRng(String seed) {
        if (seed == null) {
            throw new IllegalArgumentException("Seed must not be null");
        }
        byte[] hash = sha256(seed.getBytes(StandardCharsets.UTF_8));
        this.s0 = readLongBigEndian(hash, 0);
        this.s1 = readLongBigEndian(hash, 8);
        this.s2 = readLongBigEndian(hash, 16);
        this.s3 = readLongBigEndian(hash, 24);
        if ((this.s0 | this.s1 | this.s2 | this.s3) == 0L) {
            this.s0 = FALLBACK_SEED;
        }
    }

    /**
     * Generates the next 64-bit pseudo-random value using Xoshiro256**.
     */
    public long nextLong() {
        long result = Long.rotateLeft(this.s1 * 5L, 7) * 9L;
        long t = this.s1 << 17;

        this.s2 ^= this.s0;
        this.s3 ^= this.s1;
        this.s1 ^= this.s2;
        this.s0 ^= this.s3;

        this.s2 ^= t;
        this.s3 = Long.rotateLeft(this.s3, 45);

        return result;
    }

    /**
     * Returns a uniformly distributed integer in {@code [0, bound)} without modulo bias.
     */
    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("Bound must be positive: " + bound);
        }
        long threshold = (1L << 32) % bound;
        while (true) {
            long r = nextLong() >>> 32;
            if (r >= threshold) {
                return (int) (r % bound);
            }
        }
    }

    private static byte[] sha256(byte[] input) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(input);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    private static long readLongBigEndian(byte[] bytes, int offset) {
        return ((long) (bytes[offset] & 0xFF) << 56)
                | ((long) (bytes[offset + 1] & 0xFF) << 48)
                | ((long) (bytes[offset + 2] & 0xFF) << 40)
                | ((long) (bytes[offset + 3] & 0xFF) << 32)
                | ((long) (bytes[offset + 4] & 0xFF) << 24)
                | ((long) (bytes[offset + 5] & 0xFF) << 16)
                | ((long) (bytes[offset + 6] & 0xFF) << 8)
                | ((long) (bytes[offset + 7] & 0xFF));
    }
}
