package dev.thalisson.thumbhop;

class KeyGrid {
    private static final int ROW_WEIGHT = 20;

    static float cost(float dx, float dy, int dirX, int dirY, int keyHeight) {
        float along = dirX != 0 ? dx * dirX : dy * dirY;
        float across = Math.abs(dirX != 0 ? dy : dx);
        if (along < keyHeight / 3f) return Float.MAX_VALUE;
        if (dirX != 0) return across < keyHeight / 2f ? along : Float.MAX_VALUE;
        return along * ROW_WEIGHT + across;
    }

    public static void main(String[] args) {
        check(cost(174, 0, 1, 0, 108) < cost(348, 0, 1, 0, 108), "vizinha antes da seguinte");
        check(cost(-174, 0, 1, 0, 108) == Float.MAX_VALUE, "ignora o lado oposto");
        check(cost(87, 128, 1, 0, 108) == Float.MAX_VALUE, "direita fica na mesma linha");
        check(cost(1400, 128, 0, 1, 108) < cost(0, 256, 0, 1, 108), "desce uma linha por vez");
        check(cost(87, 128, 0, 1, 108) < cost(261, 128, 0, 1, 108), "tecla mais alinhada na linha");
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
