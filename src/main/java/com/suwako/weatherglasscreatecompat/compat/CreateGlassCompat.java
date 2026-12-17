package com.suwako.weatherglasscreatecompat.compat;

import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class CreateGlassCompat {
    public enum Kind { GLASS, EXCLUDED, OTHER }

    private CreateGlassCompat() {}

    // First queried during client model baking, after block registration.
    private static final class Index {
        static final Map<Block, Kind> BY_BLOCK = BuiltInRegistries.BLOCK.entrySet().stream()
                .filter(e -> "create".equals(e.getKey().location().getNamespace()))
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getValue,
                        e -> classify(e.getKey().location())));
    }

    private static Kind classify(ResourceLocation id) {
        String path = id.getPath();
        return switch (path) {
            case "framed_glass_door" -> Kind.EXCLUDED;
            case "framed_glass", "framed_glass_pane", "framed_glass_trapdoor",
                 "horizontal_framed_glass", "horizontal_framed_glass_pane",
                 "vertical_framed_glass", "vertical_framed_glass_pane",
                 "tiled_glass", "tiled_glass_pane" -> Kind.GLASS;
            default -> path.endsWith("_window") || path.endsWith("_window_pane")
                    ? Kind.GLASS : Kind.OTHER;
        };
    }

    public static Kind kind(BlockState state) {
        return Index.BY_BLOCK.getOrDefault(state.getBlock(), Kind.OTHER);
    }

    public static boolean isCreateGlass(BlockState state) {
        return kind(state) == Kind.GLASS;
    }
}
