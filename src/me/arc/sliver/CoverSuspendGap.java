package me.arc.sliver;

final class CoverSuspendGap {
    private static final long MIN_SUSPEND_MS = 450;

    static boolean confirmed(long j, long j2, long j3, long j4) {
        return j >= 0 && j2 >= 0 && j3 >= j && j4 >= j2 && (j4 - j2) - (j3 - j) >= MIN_SUSPEND_MS;
    }

    private CoverSuspendGap() {
    }
}
