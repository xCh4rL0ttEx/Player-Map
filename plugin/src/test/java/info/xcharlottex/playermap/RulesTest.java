package info.xcharlottex.playermap;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RulesTest {

    // the mod reads 1 map, 2 players, 4 mobs, 8 caves
    @Test
    void messageMatchesTheMod() {
        assertArrayEquals(new byte[]{15}, Rules.ALL.message());
        assertArrayEquals(new byte[]{1}, new Rules(true, false, false, false).message());
        assertArrayEquals(new byte[]{2}, new Rules(false, true, false, false).message());
        assertArrayEquals(new byte[]{4}, new Rules(false, false, true, false).message());
        assertArrayEquals(new byte[]{8}, new Rules(false, false, false, true).message());
    }

    @Test
    void worldsFillInFromTheMainRules() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("mobs: false\nworlds:\n  pvp:\n    players: false\n");
        Rules main = Rules.from(config, Rules.ALL);
        assertEquals(new Rules(true, true, false, true), main);
        assertEquals(new Rules(true, false, false, true), Rules.from(config.getConfigurationSection("worlds.pvp"), main));
        assertEquals(main, Rules.from(config.getConfigurationSection("worlds.other"), main));
    }

    @Test
    void defaultConfigAllowsEverything() throws Exception {
        try (var file = new InputStreamReader(getClass().getResourceAsStream("/config.yml"), StandardCharsets.UTF_8)) {
            assertEquals(Rules.ALL, Rules.from(YamlConfiguration.loadConfiguration(file), Rules.ALL));
        }
    }
}
