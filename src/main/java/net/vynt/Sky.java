package net.vynt;

/** Настройки неба и тумана. Индекс 0 означает «как в игре». */
public final class Sky {
    public static final String[] NAMES = {"Обычный", "Фиолетовый", "Розовый", "Бирюзовый", "Закат", "Ночной"};
    private static final int[] COLORS = {0, 0x7A4BD8, 0xF28CC0, 0x3CC9C2, 0xFF7A45, 0x0B0C24};

    public static int index(String key, int fallback) {
        try {
            return Integer.parseInt(VyntVisuals.config.getProperty(key, String.valueOf(fallback)));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static int color(String key) {
        return COLORS[Math.floorMod(index(key, 0), COLORS.length)];
    }

    public static float distance() {
        return Math.max(20, Math.min(100, index("dist", 100))) / 100f;
    }
}
