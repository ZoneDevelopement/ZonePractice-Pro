package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.api.Interface.BotSetup;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BotSetupTest {

    private static final BotOptions OPTIONS = new BotOptions("test", Map.of());

    @Test
    void fourArgumentConstructorUsesTeamSizeOne() {
        assertEquals(1, new BotSetup("ladder", null, 1, OPTIONS).teamSize());
    }

    @Test
    void teamSizeOutsideOneToFourIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new BotSetup("ladder", null, 1, OPTIONS, 0));
        assertThrows(IllegalArgumentException.class, () -> new BotSetup("ladder", null, 1, OPTIONS, 5));
        assertEquals(4, new BotSetup("ladder", null, 1, OPTIONS, 4).teamSize());
    }
}
