package com.suwako.weatherglasscreatecompat.mixin;

import com.duffopuffo.weatherglass.client.GlassBlocks;
import com.suwako.weatherglasscreatecompat.compat.CreateGlassCompat;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GlassBlocks.class, remap = false)
public class GlassBlocksMixin {

    // Let GlassBlocks.is apply the global switch, Only chosen and per-block choices.
    @Inject(method = "is", at = @At("HEAD"), cancellable = true)
    private static void wgcc$excludeDoor(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (CreateGlassCompat.isWeatherFilmExcluded(state)) {
            cir.setReturnValue(false);
        }
    }

    // Bake candidates even when disabled so toggling settings works without a reload.
    @Inject(method = {"auto", "candidate"}, at = @At("HEAD"), cancellable = true, require = 2)
    private static void wgcc$recognizeGlass(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (CreateGlassCompat.isWeatherFilmExcluded(state)) {
            cir.setReturnValue(false);
        } else if (CreateGlassCompat.isCreateGlass(state)) {
            cir.setReturnValue(true);
        }
    }
}
