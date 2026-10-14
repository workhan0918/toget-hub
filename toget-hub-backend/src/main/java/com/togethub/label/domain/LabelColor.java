package com.togethub.label.domain;

public enum LabelColor {
    RED("#EF4444"),
    ORANGE("#F97316"),
    YELLOW("#EAB308"),
    GREEN("#22C55E"),
    BLUE("#3B82F6"),
    PURPLE("#A855F7"),
    PINK("#EC4899"),
    GRAY("#6B7280");

    private final String hexCode;

    LabelColor(String hexCode) {
        this.hexCode = hexCode;
    }

    public String getHexCode() {
        return hexCode;
    }
}
