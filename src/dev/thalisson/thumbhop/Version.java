package dev.thalisson.thumbhop;

import java.util.Arrays;

final class Version {
    private Version() {
    }

    static boolean isNewer(String offered, String installed) {
        return Arrays.compare(numbers(offered), numbers(installed)) > 0;
    }

    private static int[] numbers(String version) {
        return Arrays.stream(version.split("\\.")).mapToInt(Integer::parseInt).toArray();
    }

    public static void main(String[] args) {
        check(isNewer("1.1.1", "1.1.0"), "patch");
        check(isNewer("1.10.0", "1.9.0"), "compares numbers, not text");
        check(!isNewer("1.1.0", "1.1.0"), "same version");
        check(!isNewer("1.1.0", "1.2.0"), "older version");
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
