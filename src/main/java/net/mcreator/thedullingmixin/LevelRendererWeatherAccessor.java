package net.mcreator.thedullingmixin;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({LevelRenderer.class})
public interface LevelRendererWeatherAccessor {
   @Accessor("rainSizeX")
   float[] thedulling$rainSizeX();

   @Accessor("rainSizeZ")
   float[] thedulling$rainSizeZ();
}
