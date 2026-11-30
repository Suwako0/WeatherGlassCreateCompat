package com.suwako.weatherglasscreatecompat;

import com.duffopuffo.weatherglass.client.FilmLayout;
import com.duffopuffo.weatherglass.neoforge.NeoGlassModel;
import com.suwako.weatherglasscreatecompat.compat.CreateGlassCompat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult;

/**
 * Client-side addon entry point.
 *
 * <p>Weather Glass wraps glass models in {@code ModifyBakingResult}. Create's
 * connected-glass (CTModel) replacement runs later in the same event and
 * discards that wrapper for framed glass and glass panes, which is why only
 * the door - which has no CTModel - receives a weather film. We re-wrap those
 * models after Create has finished, using Weather Glass's own model wrapper.</p>
 */
@Mod(WeatherglassCreateCompat.MOD_ID)
public final class WeatherglassCreateCompat {

    public static final String MOD_ID = "weatherglass_create_compat";

    public WeatherglassCreateCompat(IEventBus modBus) {
        if (ModList.get().isLoaded("weatherglass") && ModList.get().isLoaded("create")) {
            // Our mod loads AFTER Create, so this listener runs after Create's
            // model replacement and after Weather Glass's original wrapping.
            modBus.addListener(WeatherglassCreateCompat::rewrapCreateGlass);
            modBus.addListener(FMLClientSetupEvent.class, event ->
                    event.enqueueWork(WeatherglassCreateCompat::useTranslucentRenderLayer));
        }
    }

    private static void rewrapCreateGlass(ModifyBakingResult event) {
        Function<Material, TextureAtlasSprite> sprites = event.getTextureGetter();
        FilmLayout.Films films = FilmLayout.films(
                id -> sprites.apply(new Material(TextureAtlas.LOCATION_BLOCKS, id)));

        event.getModels().replaceAll((id, model) -> {
            if ("inventory".equals(id.variant()) || !BuiltInRegistries.BLOCK.containsKey(id.id())) {
                return model;
            }
            Block block = BuiltInRegistries.BLOCK.get(id.id());
            BlockState state = block.defaultBlockState();
            if (CreateGlassCompat.isWeatherFilmExcluded(state)
                    || !CreateGlassCompat.isCreateGlass(state)
                    || model instanceof NeoGlassModel) {
                return model;
            }
            return new NeoGlassModel(model, films);
        });
    }

    private static void useTranslucentRenderLayer() {
        List<Block> glass = new ArrayList<>();
        BuiltInRegistries.BLOCK.forEach(block -> {
            BlockState state = block.defaultBlockState();
            if (!CreateGlassCompat.isWeatherFilmExcluded(state)
                    && CreateGlassCompat.isCreateGlass(state)) {
                glass.add(block);
            }
        });
        for (Block block : glass) {
            ItemBlockRenderTypes.setRenderLayer(block, RenderType.translucent());
        }
    }
}
