package com.suwako.weatherglasscreatecompat;

import com.duffopuffo.weatherglass.client.FilmLayout;
import com.duffopuffo.weatherglass.forge.ForgeGlassModel;
import com.suwako.weatherglasscreatecompat.compat.CreateGlassCompat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Client-side addon entry point.
 *
 * <p>Weather Glass wraps glass models in {@code ModelEvent.ModifyBakingResult}. Create's
 * connected-glass (CTModel) replacement runs later in the same event and discards that
 * wrapper for framed glass and glass panes, which is why only the door - which has no
 * CTModel - receives a weather film. We re-wrap those models after Create has finished,
 * using Weather Glass's own model wrapper.</p>
 */
@Mod(WeatherglassCreateCompat.MOD_ID)
public final class WeatherglassCreateCompat {

    public static final String MOD_ID = "weatherglass_create_compat";

    public WeatherglassCreateCompat() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        if (ModList.get().isLoaded("weatherglass") && ModList.get().isLoaded("create")) {
            // Our mod loads AFTER Create, so this listener runs after Create's
            // model replacement and after Weather Glass's original wrapping.
            modBus.addListener(WeatherglassCreateCompat::rewrapCreateGlass);
            modBus.addListener(WeatherglassCreateCompat::clientSetup);
        }
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(CreateGlassDefaults::apply);
        event.enqueueWork(WeatherglassCreateCompat::useTranslucentRenderLayer);
    }

    private static void rewrapCreateGlass(ModelEvent.ModifyBakingResult event) {
        // 1.20.1 的 ModifyBakingResult 没有 texture getter，且模型烘焙跑在 worker 线程上，
        // 此时方块图集已经拼接完成但不宜直接访问。与 Weather Glass 自己一样用懒加载：
        // 真正取精灵图发生在第一次渲染（主线程），之后缓存。
        Supplier<FilmLayout.Films> films = new LazyFilms();

        event.getModels().replaceAll((id, model) -> {
            if (!(id instanceof ModelResourceLocation location)
                    || "inventory".equals(location.getVariant())) {
                return model;
            }
            ResourceLocation blockId = new ResourceLocation(location.getNamespace(), location.getPath());
            if (!BuiltInRegistries.BLOCK.containsKey(blockId)) {
                return model;
            }
            Block block = BuiltInRegistries.BLOCK.get(blockId);
            BlockState state = block.defaultBlockState();
            if (CreateGlassCompat.isWeatherFilmExcluded(state)
                    || !CreateGlassCompat.isCreateGlass(state)
                    || model instanceof ForgeGlassModel) {
                return model;
            }
            return new ForgeGlassModel(model, films);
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

    /**
     * Resolves the block atlas lazily, on the render thread. Mirrors
     * {@code WeatherGlassForge.LazyFilms}, which is package-private.
     */
    private static final class LazyFilms implements Supplier<FilmLayout.Films> {

        private FilmLayout.Films films;

        @Override
        public synchronized FilmLayout.Films get() {
            if (films == null) {
                TextureAtlas atlas = (TextureAtlas) Minecraft.getInstance()
                        .getTextureManager()
                        .getTexture(TextureAtlas.LOCATION_BLOCKS);
                films = FilmLayout.films(atlas::getSprite);
            }
            return films;
        }
    }
}
