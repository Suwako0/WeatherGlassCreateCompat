package com.suwako.weatherglasscreatecompat;

import com.duffopuffo.weatherglass.WeatherGlassConfig;
import com.duffopuffo.weatherglass.client.GlassBlocks;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.slf4j.Logger;

final class CreateGlassDefaults {
    private static final Logger LOGGER = LogUtils.getLogger();
    // Weather Glass 0.6.2 uses the working directory's config folder and rewrites
    // its properties on save, so keep the one-time marker outside that file.
    private static final Path CONFIG = Path.of("config", "weatherglass.properties");
    private static final Path MARKER = CONFIG.resolveSibling("weatherglass_create_compat.initialized");

    private CreateGlassDefaults() {}

    static void apply() {
        WeatherGlassConfig config = WeatherGlassConfig.get();
        boolean firstRun = Files.notExists(MARKER);
        boolean enabled = config.glassModsAuto.contains("create")
                || config.glassModsChosen.contains("create");
        // An absent entry also covers a fresh Weather Glass config after a reset.
        if (!firstRun && (enabled || config.glassModsOff.contains("create"))) {
            return;
        }

        try {
            if (!enabled) {
                GlassBlocks.setModState("create", GlassBlocks.ModState.AUTO);
                // The setter logs write failures without throwing. Only mark a
                // successful migration so a read-only config can be retried.
                Properties saved = new Properties();
                try (var reader = Files.newBufferedReader(CONFIG)) {
                    saved.load(reader);
                }
                if (!String.join(",", config.glassModsAuto).equals(saved.getProperty("glass_mods_auto"))) {
                    LOGGER.warn("Could not persist Create glass defaults in {}", CONFIG);
                    return;
                }
                LOGGER.info("Enabled Auto for Create in Weather Glass");
            }
            if (firstRun) {
                Files.createFile(MARKER);
            }
        } catch (IOException e) {
            LOGGER.warn("Could not initialize Create glass defaults", e);
        }
    }
}
