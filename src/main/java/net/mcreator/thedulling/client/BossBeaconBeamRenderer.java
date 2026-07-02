package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public class BossBeaconBeamRenderer {
   private static final ResourceLocation BEAM_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/beacon_beam.png");
   private static Level lastLevel = null;
   private static final int MAX_BEAMS_PER_FRAME = 64;

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent e) {
      if (e.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         Level level = mc.level;
         if (level != lastLevel) {
            BossBeaconClientData.clear();
            lastLevel = level;
         }

         if (level != null) {
            BossBeaconClientData.clientTick();
         }
      }
   }

   @SubscribeEvent
   public static void onClientLogout(LoggingOut e) {
      BossBeaconClientData.clear();
      lastLevel = null;
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.getInstance();
         Level level = mc.level;
         if (level != null) {
            PoseStack pose = event.getPoseStack();
            Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
            BufferSource buffer = mc.renderBuffers().bufferSource();
            long gameTime = level.getGameTime();
            float partialTick = event.getPartialTick();
            ArrayList<BossBeaconClientData.Beam> beamsSnapshot = new ArrayList<>();

            for (BossBeaconClientData.Beam b : BossBeaconClientData.beams()) {
               beamsSnapshot.add(b);
            }

            int rdChunks = (Integer)mc.options.renderDistance().get();
            double maxDist = (double)rdChunks * 16.0 + 32.0;
            double maxDistSqr = maxDist * maxDist;
            int rendered = 0;

            for (BossBeaconClientData.Beam beam : beamsSnapshot) {
               if (beam != null && beam.pos != null) {
                  double bx = (double)beam.pos.getX() + 0.5;
                  double by = (double)beam.pos.getY();
                  double bz = (double)beam.pos.getZ() + 0.5;
                  double dx = bx - cam.x;
                  double dy = by - cam.y;
                  double dz = bz - cam.z;
                  double distSqr = dx * dx + dy * dy + dz * dz;
                  if (!(distSqr > maxDistSqr)) {
                     if (rendered++ >= 64) {
                        break;
                     }

                     float[] color = new float[]{beam.r, beam.g, beam.b};
                     pose.pushPose();
                     pose.translate(dx, dy, dz);
                     int height = level.getMaxBuildHeight() - beam.pos.getY();
                     if (height < 1) {
                        height = 256;
                     }

                     BeaconRenderer.renderBeaconBeam(pose, buffer, BEAM_TEX, partialTick, 1.0F, gameTime, 0, height, color, 0.2F, 0.25F);
                     pose.popPose();
                  }
               }
            }

            buffer.endBatch();
         }
      }
   }
}
