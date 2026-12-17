package com.suwako.weatherglasscreatecompat.mixin;

import com.suwako.weatherglasscreatecompat.compat.CreateGlassCompat;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.duffopuffo.weatherglass.client.GlassBlocks", remap = false)
public class GlassBlocksMixin {
    // Leave per-block choices, the global switch and Only chosen to GlassBlocks.is.
    @Inject(method = "is", at = @At("HEAD"), cancellable = true)
    private static void wgcc$excludeDoor(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (CreateGlassCompat.kind(state) == CreateGlassCompat.Kind.EXCLUDED) {
            cir.setReturnValue(false);
        }
    }

    // Bake candidates even when disabled so toggling settings works without a reload.
    @Inject(method = {"auto", "candidate"}, at = @At("HEAD"), cancellable = true, require = 2)
    private static void wgcc$recognizeGlass(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        CreateGlassCompat.Kind kind = CreateGlassCompat.kind(state);
        if (kind != CreateGlassCompat.Kind.OTHER) {
            cir.setReturnValue(kind == CreateGlassCompat.Kind.GLASS);
        }
    }
}
