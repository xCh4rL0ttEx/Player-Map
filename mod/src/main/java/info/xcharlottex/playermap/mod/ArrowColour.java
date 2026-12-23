package info.xcharlottex.playermap.mod;

/** Colours for your own arrow. The key goes through these, and the config takes any hex colour. */
enum ArrowColour {
    WHITE("White", 0xFFFFFF),
    RED("Red", 0xFF3B3B),
    ORANGE("Orange", 0xFF9500),
    YELLOW("Yellow", 0xFFD83D),
    GREEN("Green", 0x3DFF6E),
    CYAN("Cyan", 0x00E5FF),
    BLUE("Blue", 0x4D8DFF),
    PURPLE("Purple", 0xD62BFF),
    PINK("Pink", 0xFF7AC6);

    final String label;
    final String hex;

    ArrowColour(String label, int rgb) {
        this.label = label;
        this.hex = String.format("#%06x", rgb);
    }

    /** The colour to draw with. White if the text isn't a hex colour. */
    static int read(String hex) {
        if (hex == null || !hex.trim().matches("#?[0-9a-fA-F]{6}")) return 0xFFFFFFFF;
        return 0xFF000000 | Integer.parseInt(hex.trim().replace("#", ""), 16);
    }

    /** The one after this. A colour of their own goes to the first one. */
    static ArrowColour after(String hex) {
        for (ArrowColour colour : values()) {
            if (read(colour.hex) == read(hex)) return values()[(colour.ordinal() + 1) % values().length];
        }
        return WHITE;
    }
}
