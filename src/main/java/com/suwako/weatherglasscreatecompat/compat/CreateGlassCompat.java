package com.suwako.weatherglasscreatecompat.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Name-based predicate shared by the Weather Glass mixins.
 *
 * <p>Create registers framed glass in {@code RenderType#cutout}, framed glass
 * panes in {@code cutoutMipped} and tiled glass in {@code cutout}, while
 * Weather Glass 0.6.2 only collects quads from {@code RenderType#translucent}.
 * The result is that these blocks never get a weather film even when the user
 * enables "Glass from other mods".</p>
 *
 * <p>Matching by registry name keeps this addon independent of Create's
 * classes: if Create is absent the predicate simply never matches.</p>
 */
public final class CreateGlassCompat {

    private CreateGlassCompat() {
    }

    public static boolean isCreateGlass(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!"create".equals(id.getNamespace())) {
            return false;
        }
        String path = id.getPath();
        // Pipes and fluid tanks are also made of glass-looking materials,
        // but they are not windows and must stay out of the weather film.
        if (path.contains("pipe") || path.contains("fluid")) {
            return false;
        }
        return path.contains("glass") || path.contains("window");
    }

    /**
     * Create's framed glass door is a door, not a window: rain must not stick
     * to it. Trapping the block state by name keeps this independent of
     * Create's classes, and does not affect the (separate) trapdoor block.
     */
    public static boolean isWeatherFilmExcluded(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return "create".equals(id.getNamespace()) && id.getPath().endsWith("_door");
    }
}
