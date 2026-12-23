package me.arc.sliver;

final class InnerHomeComposition {
    static final int ART_SIZE = 88;
    static final int PLAYER_HEIGHT = 98;

    static int gutter(int i) {
        return Math.max(20, Math.min(64, Math.round(i * 0.073f)));
    }

    static int topSpace(int i) {
        return i >= 600 ? 30 : 22;
    }

    static int nowWidth(int i) {
        return Math.max(148, Math.min(244, Math.round(i * 0.54f)));
    }

    static int columns(int i) {
        return Math.max(3, Math.min(7, i / 75));
    }

    static int rows(int i) {
        if (i >= 580) {
            return 4;
        }
        return i >= 435 ? 3 : 2;
    }

    static int heroTop(int i, int i2) {
        if (i2 <= 0 || i <= 0) {
            return 0;
        }
        float f = i2;
        if (f < i * 1.35f) {
            return Math.max(0, Math.min(42, Math.round((i2 - 270) * 0.24f)));
        }
        return Math.max(16, Math.min(245, Math.min(Math.round(f * 0.23f), i2 - 350)));
    }

    static int heroGutter(int i) {
        return Math.max(gutter(i), Math.min(72, Math.round(i * 0.12f)));
    }

    static int favoritesGap(int i, int i2) {
        return (((float) i2) < ((float) i) * 1.35f || i2 < 620) ? 9 : 23;
    }

    static int favoriteRow(boolean z) {
        return z ? 54 : 62;
    }

    static boolean inlineMedia(int i, int i2) {
        return i >= 330 && i2 >= 620 && ((float) i2) >= ((float) i) * 1.4f;
    }

    private InnerHomeComposition() {
    }
}
