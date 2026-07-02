package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class TitleMenuShaders {
   private static ShaderInstance MENU_DARKNESS_SHADER;

   private TitleMenuShaders() {
   }

   @SubscribeEvent
   public static void registerShaders(RegisterShadersEvent event) throws IOException {
      event.registerShader(
         new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath("thedulling", "menu_darkness"), DefaultVertexFormat.POSITION),
         shader -> MENU_DARKNESS_SHADER = shader
      );
   }

   public static ShaderInstance getMenuDarknessShader() {
      return MENU_DARKNESS_SHADER;
   }
}
