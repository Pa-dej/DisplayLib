package padej.displayLib.config;

import com.mojang.brigadier.StringReader;
import me.padej.jumper.interp.Config;
import me.padej.jumper.runtime.JTable;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;

class ScreenItemMetaTest {
    private static String argument(JTable widget) {
        return ItemComponents.argument(JmcValues.str(widget, "material"), widget.get("meta"),
                key -> true, message -> fail(message));
    }

    @Test
    void demoKeepsEnchantmentsSeparate() throws Exception {
        var screen = (JTable) Config.load(Path.of("src/main/resources/examples/screens/demo_item_meta.jmc"));
        var items = new HashMap<String, String>();
        for (Object entry : JmcValues.list(screen, "widgets")) {
            var widget = (JTable) entry;
            if (JmcValues.has(widget, "material")) items.put(JmcValues.str(widget, "id"), argument(widget));
        }
        assertEquals("diamond", items.get("plain"));
        assertEquals("diamond[enchantments={\"minecraft:lure\":3}]", items.get("lure"));
        assertTrue(items.get("rod").contains("\"minecraft:luck_of_the_sea\":2"));
    }

    @Test
    void skipsOnlyInvalidEnchantments() {
        var data = (JTable) Config.parse("""
                dyn meta = { enchantments: { lure: 3, unknown: 1, fortune: 0, sharpness: 1.5, power: 256 } };
                """);
        var warnings = new ArrayList<String>();
        var result = ItemComponents.argument("diamond", data.get("meta"),
                key -> !key.getKey().equals("unknown"), warnings::add);
        assertEquals("diamond[enchantments={\"minecraft:lure\":3}]", result);
        assertEquals(4, warnings.size());
    }

    @Test
    void preservesTypedSnbtAndComponentRemoval() {
        String patch = "[!minecraft:damage,minecraft:custom_data={Case:[I;1,2],n:5.0f,b:1b}]";
        assertEquals("diamond_axe" + patch, ItemComponents.argument("DIAMOND_AXE" + patch, null, null, null));
        assertEquals("diamond_axe" + patch, ItemComponents.argument("DIAMOND_AXE", patch, null, null));
        assertThrows(IllegalArgumentException.class, () -> ItemComponents.argument("axe[]", patch, null, null));
    }

    @Test
    void minecraftParsesNexoComponents() throws Exception {
        var screen = (JTable) Config.load(Path.of("src/main/resources/examples/screens/demo_item_components.jmc"));
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var parser = new ItemParser(net.minecraft.data.registries.VanillaRegistries.createWorldLookup());
        var patches = new HashMap<String, net.minecraft.core.component.DataComponentPatch>();
        for (Object entry : JmcValues.list(screen, "widgets")) {
            var widget = (JTable) entry;
            if (!JmcValues.has(widget, "material")) continue;
            var input = new StringReader(argument(widget));
            patches.put(JmcValues.str(widget, "id"), parser.parse(input).components());
            assertFalse(input.canRead());
        }
        var patch = patches.get("nexo");
        var empty = DataComponentMap.EMPTY;
        assertEquals("nexo:northern_axe", patch.get(empty, DataComponents.ITEM_MODEL).toString());
        var values = patch.get(empty, DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty("PublicBukkitValues");
        assertEquals("northern_axe", values.getString("nexo:id").orElseThrow());
        assertNotNull(patch.get(empty, DataComponents.WEAPON));
        assertNotNull(patch.get(empty, DataComponents.ENCHANTMENTS));
        assertNotNull(patch.get(empty, DataComponents.LORE));

        var raw = patches.get("raw");
        assertEquals(1001.0f, raw.get(empty, DataComponents.CUSTOM_MODEL_DATA).floats().getFirst());
        assertNotNull(raw.get(empty, DataComponents.UNBREAKABLE));
        assertEquals(Boolean.TRUE, raw.get(empty, DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
        var custom = raw.get(empty, DataComponents.CUSTOM_DATA).copyTag();
        assertInstanceOf(net.minecraft.nbt.ByteTag.class, custom.getCompoundOrEmpty("custom:custom").get("b"));
        assertInstanceOf(net.minecraft.nbt.FloatTag.class, custom.getCompoundOrEmpty("custom:custom").get("f"));
    }
}
