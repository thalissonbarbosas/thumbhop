package dev.thalisson.thumbhop;

enum Theme {
    NIGHT(R.string.theme_night, false, 0xFF101319, 0xFF0B0D12, 0xFF1A1E27, 0xFF262B37, 0xFFF1F2F5, 0xFFB3B9C6, 0xFF8F96A6, 0xFFFCA311, 0xFF1A1408),
    ONE_DARK(R.string.theme_one_dark, false, 0xFF282C34, 0xFF21252B, 0xFF31363F, 0xFF3E4451, 0xFFE6E9EF, 0xFFBCC3CF, 0xFFAAB1BF, 0xFF61AFEF, 0xFF16202B),
    NORD(R.string.theme_nord, false, 0xFF2E3440, 0xFF272C36, 0xFF3B4252, 0xFF465063, 0xFFECEFF4, 0xFFD0D7E3, 0xFFBAC3D3, 0xFF88C0D0, 0xFF1F2630),
    LIGHT(R.string.theme_light, true, 0xFFF5F6F8, 0xFFE9EBEF, 0xFFFFFFFF, 0xFFE1E5EC, 0xFF1B1F27, 0xFF4A5160, 0xFF5E6675, 0xFFBF5000, 0xFFFFFFFF),
    SAND(R.string.theme_sand, true, 0xFFFAF4E8, 0xFFF0E7D6, 0xFFFFFCF5, 0xFFEBDFC8, 0xFF3A3128, 0xFF5C5142, 0xFF6B5F4E, 0xFF0F766E, 0xFFFFFFFF);

    final int label;
    final boolean light;
    final int ground;
    final int rail;
    final int surface;
    final int raised;
    final int text;
    final int textSecondary;
    final int textMuted;
    final int accent;
    final int onAccent;

    Theme(int label, boolean light, int ground, int rail, int surface, int raised, int text, int textSecondary, int textMuted, int accent, int onAccent) {
        this.label = label;
        this.light = light;
        this.ground = ground;
        this.rail = rail;
        this.surface = surface;
        this.raised = raised;
        this.text = text;
        this.textSecondary = textSecondary;
        this.textMuted = textMuted;
        this.accent = accent;
        this.onAccent = onAccent;
    }

    int hairline() {
        return text & 0x14FFFFFF;
    }

    int keyEdge() {
        return text & 0x52FFFFFF;
    }

    static Theme named(String name) {
        for (Theme theme : values()) {
            if (theme.name().equals(name)) return theme;
        }
        return NIGHT;
    }
}
