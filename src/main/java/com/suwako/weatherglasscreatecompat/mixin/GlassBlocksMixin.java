package com.suwako.weatherglasscreatecompat.mixin;

import com.duffopuffo.weatherglass.WeatherGlassConfig;
import com.duffopuffo.weatherglass.client.GlassBlocks;
import com.suwako.weatherglasscreatecompat.compat.CreateGlassCompat;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Accept Create glass in Weather Glass's candidate check.
 *
 * <p>Weather Glass's heuristic can miss connected glass, so in "Only chosen"
 * mode {@link GlassBlocks#is(BlockState)} may return false for these blocks.
 * We only override that decision when the user has globally enabled glass from
 * other mods and has not switched the whole {@code create} mod off.</p>
 */
@Mixin(value = GlassBlocks.class, remap = false)
public class GlassBlocksMixin {

    @Inject(
            method = "is",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void wgcc$acceptCreateGlass(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (CreateGlassCompat.isWeatherFilmExcluded(state)) {
            cir.setReturnValue(false);
        } else if (enabled(state)) {
            cir.setReturnValue(true);
        }
    }

    /**
     * Model wrapping in Weather Glass is driven by {@code candidate()}, not by
     * {@code is()}. Framed glass variants that miss the heuristic would never
     * get a {@code NeoGlassModel} wrapper otherwise.
     */
    @Inject(
            method = "candidate",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void wgcc$candidateCreateGlass(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (CreateGlassCompat.isWeatherFilmExcluded(state)) {
            cir.setReturnValue(false);
        } else if (enabled(state)) {
            cir.setReturnValue(true);
        }
    }

    private static boolean enabled(BlockState state) {
        return WeatherGlassConfig.get().glassMods
                && CreateGlassCompat.isCreateGlass(state)
                && GlassBlocks.modState("create") != GlassBlocks.ModState.OFF;
    }
}
