package dev.nandi0813.practice.manager.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nandi0813.practice.manager.backend.BackendUtil;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

final class GUIItemTextureTest extends PluginTestBase {

    @Test
    void textureKeyIsReadForPlayerHead() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("item.MATERIAL", "PLAYER_HEAD");
        config.set("item.TEXTURE", "abc=");

        GUIItem guiItem = BackendUtil.getGuiItem(config, "item");
        assertEquals("abc=", guiItem.getTexture());
        // MockBukkit drops data components on copy, so the rendered skin is checked on a live server.
        assertEquals(Material.PLAYER_HEAD, guiItem.get().getType());
    }

    @Test
    void textureIsKeptByCloneItem() {
        GUIItem guiItem = new GUIItem(Material.PLAYER_HEAD).setTexture("abc=");
        assertEquals("abc=", guiItem.cloneItem().getTexture());
    }

    @Test
    void textureOnOtherMaterialIsIgnored() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("item.MATERIAL", "DIRT");
        config.set("item.TEXTURE", "abc=");

        assertEquals(Material.DIRT, BackendUtil.getGuiItem(config, "item").get().getType());
    }
}
