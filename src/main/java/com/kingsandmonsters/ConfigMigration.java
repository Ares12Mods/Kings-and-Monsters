package com.kingsandmonsters;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Carries settings from a config file laid out the old way into the new sections. The old file is set
 * aside, a tidy one is written in its place, and the player's values are put back into it.
 */
final class ConfigMigration {
    private ConfigMigration() {
    }

    /** Must run before the config is registered, which is when the file is first read. */
    static void carryOver(IEventBus modBus, String fileName, String oldMarker, ForgeConfigSpec spec,
            Map<ForgeConfigSpec.ConfigValue<?>, String> oldPaths) {
        Path file = FMLPaths.CONFIGDIR.get().resolve(fileName);
        if (!Files.exists(file)) {
            return;
        }
        Map<ForgeConfigSpec.ConfigValue<?>, Object> kept = new LinkedHashMap<>();
        try {
            CommentedConfig old;
            try (Reader reader = Files.newBufferedReader(file)) {
                old = new TomlParser().parse(reader);
            }
            if (!old.contains(Arrays.asList(oldMarker))) {
                return;
            }
            oldPaths.forEach((setting, path) -> {
                Object value = old.get(Arrays.asList(path.split("\\.")));
                if (value != null) {
                    kept.put(setting, value);
                }
            });
            Files.move(file, file.resolveSibling(fileName + ".before-2.2.0"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException problem) {
            // An unreadable file is left for the game to deal with, as it always has been.
            KingsAndMonsters.LOGGER.warn("Could not carry over the settings in {}", fileName, problem);
            return;
        }
        modBus.addListener((ModConfigEvent.Loading event) -> {
            if (event.getConfig().getSpec() == spec) {
                kept.forEach(ConfigMigration::restore);
                kept.clear();
                spec.save();
            }
        });
    }

    @SuppressWarnings("unchecked")
    private static void restore(ForgeConfigSpec.ConfigValue<?> setting, Object value) {
        Object fallback = setting.getDefault();
        if (fallback instanceof Double && value instanceof Number number) {
            ((ForgeConfigSpec.ConfigValue<Double>) setting).set(number.doubleValue());
        } else if (fallback instanceof Integer && value instanceof Number number) {
            ((ForgeConfigSpec.ConfigValue<Integer>) setting).set(number.intValue());
        } else if (fallback instanceof Boolean && value instanceof Boolean flag) {
            ((ForgeConfigSpec.ConfigValue<Boolean>) setting).set(flag);
        }
    }
}
