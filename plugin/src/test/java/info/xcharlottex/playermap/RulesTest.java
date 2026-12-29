package info.xcharlottex.playermap;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RulesTest {

    // the mod reads 1 map, 2 players, 4 mobs, 8 caves, then 1 compass, 2 clock, then 1 homes, 2 waypoints
    @Test
    void messageMatchesTheMod() {
        assertArrayEquals(new byte[]{15, 3, 3}, Rules.ALL.message());
        assertArrayEquals(new byte[]{1, 0, 0}, new Rules(true, false, false, false, false, false, false, false).message());
        assertArrayEquals(new byte[]{2, 0, 0}, new Rules(false, true, false, false, false, false, false, false).message());
        assertArrayEquals(new byte[]{4, 0, 0}, new Rules(false, false, true, false, false, false, false, false).message());
        assertArrayEquals(new byte[]{8, 0, 0}, new Rules(false, false, false, true, false, false, false, false).message());
        assertArrayEquals(new byte[]{0, 1, 0}, new Rules(false, false, false, false, true, false, false, false).message());
        assertArrayEquals(new byte[]{0, 2, 0}, new Rules(false, false, false, false, false, true, false, false).message());
        assertArrayEquals(new byte[]{0, 0, 1}, new Rules(false, false, false, false, false, false, true, false).message());
        assertArrayEquals(new byte[]{0, 0, 2}, new Rules(false, false, false, false, false, false, false, true).message());
    }

    @Test
    void worldsFillInFromTheMainRules() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("mobs: false\nwaypoints: false\nworlds:\n  pvp:\n    players: false\n    clock: false\n");
        Rules main = Rules.from(config, Rules.ALL);
        assertEquals(new Rules(true, true, false, true, true, true, true, false), main);
        assertEquals(new Rules(true, false, false, true, true, false, true, false), Rules.from(config.getConfigurationSection("worlds.pvp"), main));
        assertEquals(main, Rules.from(config.getConfigurationSection("worlds.other"), main));
    }

    @Test
    void bedIsThreeNumbersThenTheDimension() {
        assertArrayEquals(new byte[]{0, 0, 0, 10, 0, 0, 0, 64, -1, -1, -1, -20, 'a', ':', 'b'}, BedSpot.message("a:b", 10, 64, -20));
    }

    @Test
    void noHomesIsAnEmptyList() {
        assertArrayEquals(Homes.NONE, Homes.message(java.util.Map.of()));
    }

    @Test
    void defaultConfigAllowsEverything() throws Exception {
        try (var file = new InputStreamReader(getClass().getResourceAsStream("/config.yml"), StandardCharsets.UTF_8)) {
            assertEquals(Rules.ALL, Rules.from(YamlConfiguration.loadConfiguration(file), Rules.ALL));
        }
    }
}
