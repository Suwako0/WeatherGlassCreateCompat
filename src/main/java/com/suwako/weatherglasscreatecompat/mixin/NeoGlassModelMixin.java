package com.suwako.weatherglasscreatecompat.mixin;

import com.duffopuffo.weatherglass.client.FilmClip;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import com.suwako.weatherglasscreatecompat.compat.CreateGlassCompat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Collect glass rectangles from the render passes Create actually uses.
 *
 * <p>The stock {@code translucentRects} returns an empty list for cutout
 * blocks, so {@code FilmLayout.emit} has nothing to clip the film against.
 * We reuse Weather Glass's own public {@link FilmClip#note} API and include
 * translucent, cutout and cutoutMipped quads for Create glass only.</p>
 */
@Pseudo
@Mixin(targets = "com.duffopuffo.weatherglass.neoforge.NeoGlassModel", remap = false)
public class NeoGlassModelMixin {

    @Unique
    private static final RenderType[] PASSES = {
            RenderType.translucent(),
            RenderType.cutout(),
            RenderType.cutoutMipped()
    };

    @Inject(
            method = "translucentRects",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void wgcc$createGlassRects(
            BakedModel model,
            BlockState state,
            ModelData data,
            CallbackInfoReturnable<List<FilmClip.Rect>> cir
    ) {
        if (!CreateGlassCompat.isCreateGlass(state)) {
            return;
        }

        RandomSource random = RandomSource.create(42L);
        ChunkRenderTypeSet types = model.getRenderTypes(state, random, data);
        List<FilmClip.Rect> rects = new ArrayList<>();

        for (int i = 0; i <= 6; i++) {
            Direction side = i < 6 ? Direction.from3DDataValue(i) : null;
            for (RenderType pass : PASSES) {
                if (!types.contains(pass)) {
                    continue;
                }
                random.setSeed(42L);
                for (BakedQuad quad : model.getQuads(state, side, random, data, pass)) {
                    int[] vertices = quad.getVertices();
                    int stride = vertices.length / 4;
                    FilmClip.note(
                            rects,
                            v -> Float.intBitsToFloat(vertices[v * stride]),
                            v -> Float.intBitsToFloat(vertices[v * stride + 1]),
                            v -> Float.intBitsToFloat(vertices[v * stride + 2])
                    );
                }
            }
        }

        cir.setReturnValue(rects);
    }
}
