package net.mcreator.thedulling.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeFogColor;
import net.minecraftforge.client.event.ViewportEvent.RenderFog;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   value = {Dist.CLIENT},
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class DullingFogClient {
   private static final ResourceLocation DIM_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "heart_of_the_dulling");

   private DullingFogClient() {
   }

   private static float clamp(float v, float a, float b) {
      return v < a ? a : (v > b ? b : v);
   }

   private static float lerp(float a, float b, float t) {
      return a + (b - a) * t;
   }

   private static float smooth01(float t) {
      t = clamp(t, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private static boolean inOurDimension(Level level) {
      return level != null && level.dimension().location().equals(DIM_ID);
   }

   @SubscribeEvent
   public static void onComputeFogColor(ComputeFogColor event) {
      Minecraft mc = Minecraft.getInstance();
      Level level = mc.level;
      if (inOurDimension(level)) {
         Camera cam = mc.gameRenderer.getMainCamera();
         double x = cam.getPosition().x;
         double y = cam.getPosition().y;
         double z = cam.getPosition().z;
         float h = clamp((float)(y / 1024.0), 0.0F, 1.0F);
         float dayFrac = (float)(((double)level.getDayTime() + event.getPartialTick()) % 24000.0 / 24000.0);
         float wave = (float)Math.sin((x + z) * 0.002 + (double)dayFrac * Math.PI * 2.0) * 0.04F;
         float rBottom = 0.12F;
         float gBottom = 0.02F;
         float bBottom = 0.16F;
         float rTop = 0.1F;
         float gTop = 0.2F;
         float bTop = 0.22F;
         float belt = smooth01((float)((y - 240.0) / 80.0)) * (1.0F - smooth01((float)((y - 320.0) / 80.0)));
         float halo = smooth01((float)((y - 960.0) / 64.0));
         float r = lerp(rBottom, rTop, h);
         float g = lerp(gBottom, gTop, h);
         float b = lerp(bBottom, bTop, h);
         g += 0.1F * belt;
         b += 0.12F * halo;
         r -= 0.05F * belt;
         r += wave;
         g += wave;
         b += wave;
         event.setRed(clamp(r, 0.0F, 1.0F));
         event.setGreen(clamp(g, 0.0F, 1.0F));
         event.setBlue(clamp(b, 0.0F, 1.0F));
      }
   }

   @SubscribeEvent
   public static void onRenderFog(RenderFog event) {
      Minecraft mc = Minecraft.getInstance();
      Level level = mc.level;
      if (inOurDimension(level)) {
         Camera cam = mc.gameRenderer.getMainCamera();
         double y = cam.getPosition().y;
         float baseNear = 8.0F;
         float baseFar = 128.0F;
         float belt = smooth01((float)((y - 240.0) / 80.0)) * (1.0F - smooth01((float)((y - 320.0) / 80.0)));
         float beltNear = lerp(baseNear, 20.0F, belt);
         float beltFar = lerp(baseFar, 72.0F, belt);
         float halo = smooth01((float)((y - 960.0) / 64.0));
         float haloNear = lerp(beltNear, 6.0F, halo);
         float haloFar = lerp(beltFar, 192.0F, halo);
         event.setNearPlaneDistance(haloNear);
         event.setFarPlaneDistance(haloFar);
      }
   }
}
