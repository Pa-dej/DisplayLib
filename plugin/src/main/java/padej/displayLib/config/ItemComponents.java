package padej.displayLib.config;

import me.padej.jumper.runtime.JTable;
import net.minecraft.nbt.StringTag;
import org.bukkit.NamespacedKey;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Формирует аргумент предмета для ванильного парсера /give. */
final class ItemComponents {
    private ItemComponents() {}

    static String argument(String material, Object meta, Predicate<NamespacedKey> knownEnchant,
                           Consumer<String> warn) {
        int bracket = material.indexOf('[');
        String id = (bracket < 0 ? material : material.substring(0, bracket)).trim().toLowerCase(Locale.ROOT);
        if (id.equals("carrots")) id = "carrot";
        if (bracket >= 0) {
            if (meta != null) throw new IllegalArgumentException("use either material[...] or meta");
            return id + material.substring(bracket).trim();
        }
        if (meta == null) return id;
        if (meta instanceof String raw) {
            String patch = raw.trim();
            return id + (patch.startsWith("[") ? patch : "[" + patch + "]");
        }
        if (!(meta instanceof JTable table)) throw new IllegalArgumentException("meta must be a table or string");
        StringJoiner components = new StringJoiner(",", "[", "]");
        for (Object key : table.keys()) {
            String name = key.toString().trim().toLowerCase(Locale.ROOT);
            if (NamespacedKey.fromString(name) == null) {
                throw new IllegalArgumentException("invalid component name: " + name);
            }
            Object value = table.get(key);
            if (name.equals("enchantments") || name.equals("minecraft:enchantments")) {
                if (!(value instanceof JTable enchants)) {
                    warn.accept("meta.enchantments must be a table");
                    continue;
                }
                var levels = new java.util.LinkedHashMap<String, Integer>();
                for (Object enchant : enchants.keys()) {
                    var type = NamespacedKey.fromString(enchant.toString().trim().toLowerCase(Locale.ROOT));
                    Object level = enchants.get(enchant);
                    if (type == null || !knownEnchant.test(type) || !(level instanceof Number n)
                            || n.doubleValue() != n.intValue() || n.intValue() < 1 || n.intValue() > 255) {
                        warn.accept("invalid meta.enchantments entry: " + enchant + " = " + level);
                        continue;
                    }
                    levels.put(type.toString(), n.intValue());
                }
                components.add(name + "=" + snbt(levels));
            } else {
                components.add(name + "=" + snbt(JmcValues.toJava(value)));
            }
        }
        return id + components;
    }

    static String snbt(Object value) {
        if (value instanceof String s) return StringTag.quoteAndEscape(s);
        if (value instanceof Map<?, ?> map) {
            StringJoiner fields = new StringJoiner(",", "{", "}");
            map.forEach((k, v) -> fields.add(StringTag.quoteAndEscape(k.toString()) + ":" + snbt(v)));
            return fields.toString();
        }
        if (value instanceof List<?> list) {
            StringJoiner values = new StringJoiner(",", "[", "]");
            for (Object item : list) values.add(snbt(item));
            return values.toString();
        }
        if (value instanceof Float f) return f + "f";
        if (value instanceof Double d) return d + "d";
        if (value instanceof Long l) return l + "L";
        if (value instanceof Number || value instanceof Boolean) return value.toString();
        throw new IllegalArgumentException("unsupported SNBT value: " + value);
    }
}
