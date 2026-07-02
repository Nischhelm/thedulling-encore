package net.mcreator.thedulling.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.AngelicBeamPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderStateShard.CullStateShard;
import net.minecraft.client.renderer.RenderStateShard.DepthTestStateShard;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TransparencyStateShard;
import net.minecraft.client.renderer.RenderStateShard.WriteMaskStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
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
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public class AngelicBeamClient {
   private static final Map<UUID, AngelicBeamClient.ClientBeam> ACTIVE_BEAMS = new LinkedHashMap<>();
   private static final int SEGMENTS = 10;
   private static final float[] UNIT_X = new float[11];
   private static final float[] UNIT_Z = new float[11];
   private static final RenderType ANGELIC_BEAM_RENDER;
   private static final float VISUAL_HALF_HEIGHT = 128.0F;

   public static void handleSpawn(AngelicBeamPackets.SpawnMessage msg) {
      ACTIVE_BEAMS.put(msg.id, new AngelicBeamClient.ClientBeam(msg.id, msg.dimensionId, msg.x, msg.y, msg.z, msg.radius, msg.holdTicks, msg.ageTicks));
   }

   public static void handleRemove(AngelicBeamPackets.RemoveMessage msg) {
      ACTIVE_BEAMS.remove(msg.id);
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            ACTIVE_BEAMS.clear();
         } else {
            Iterator<AngelicBeamClient.ClientBeam> it = ACTIVE_BEAMS.values().iterator();

            while (it.hasNext()) {
               AngelicBeamClient.ClientBeam beam = it.next();
               beam.ageTicks++;
               if (beam.ageTicks >= beam.totalLifetime()) {
                  it.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      ACTIVE_BEAMS.clear();
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && !ACTIVE_BEAMS.isEmpty()) {
            ResourceLocation currentDim = mc.level.dimension().location();
            Vec3 cam = event.getCamera().getPosition();
            int minY = mc.level.getMinBuildHeight();
            int maxY = mc.level.getMaxBuildHeight();
            PoseStack poseStack = event.getPoseStack();
            BufferSource bufferSource = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
            VertexConsumer vc = bufferSource.getBuffer(ANGELIC_BEAM_RENDER);
            float partialTick = event.getPartialTick();

            for (AngelicBeamClient.ClientBeam beam : ACTIVE_BEAMS.values()) {
               if (beam.dimensionId.equals(currentDim)) {
                  float visibleRadius = beam.currentRadius(partialTick);
                  if (!(visibleRadius <= 0.001F)) {
                     renderBeam(poseStack, vc, beam, cam, partialTick, minY, maxY);
                  }
               }
            }

            bufferSource.endBatch();
         }
      }
   }

   private static void renderBeam(PoseStack poseStack, VertexConsumer vc, AngelicBeamClient.ClientBeam beam, Vec3 cam, float partialTick, int minY, int maxY) {
      float radius = beam.currentRadius(partialTick);
      double worldBottom = Math.max((double)minY, beam.y - 128.0);
      double worldTop = Math.min((double)maxY, beam.y + 128.0);
      float bottomY = (float)(worldBottom - cam.y);
      float topY = (float)(worldTop - cam.y);
      if (!(topY <= bottomY)) {
         poseStack.pushPose();
         poseStack.translate(beam.x - cam.x, 0.0, beam.z - cam.z);
         Matrix4f mat = poseStack.last().pose();
         renderShell(mat, vc, bottomY, topY, radius, 28);
         renderShell(mat, vc, bottomY, topY, radius * 0.76F, 52);
         renderShell(mat, vc, bottomY, topY, radius * 0.55F, 88);
         renderShell(mat, vc, bottomY, topY, radius * 0.34F, 150);
         poseStack.popPose();
      }
   }

   private static void renderShell(Matrix4f mat, VertexConsumer vc, float bottomY, float topY, float radius, int alpha) {
      for (int i = 0; i < 10; i++) {
         float x1 = UNIT_X[i] * radius;
         float z1 = UNIT_Z[i] * radius;
         float x2 = UNIT_X[i + 1] * radius;
         float z2 = UNIT_Z[i + 1] * radius;
         addDoubleSidedQuad(vc, mat, x1, z1, x2, z2, bottomY, topY, alpha);
      }
   }

   private static void addDoubleSidedQuad(VertexConsumer vc, Matrix4f mat, float x1, float z1, float x2, float z2, float bottomY, float topY, int alpha) {
      vc.vertex(mat, x1, bottomY, z1).color(255, 255, 255, alpha).endVertex();
      vc.vertex(mat, x1, topY, z1).color(255, 255, 255, alpha).endVertex();
      vc.vertex(mat, x2, topY, z2).color(255, 255, 255, alpha).endVertex();
      vc.vertex(mat, x2, bottomY, z2).color(255, 255, 255, alpha).endVertex();
      vc.vertex(mat, x2, bottomY, z2).color(255, 255, 255, alpha).endVertex();
      vc.vertex(mat, x2, topY, z2).color(255, 255, 255, alpha).endVertex();
      vc.vertex(mat, x1, topY, z1).color(255, 255, 255, alpha).endVertex();
      vc.vertex(mat, x1, bottomY, z1).color(255, 255, 255, alpha).endVertex();
   }

   private static float smoothstep(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   static {
      for (int i = 0; i <= 10; i++) {
         float angle = (float) (Math.PI * 2) * (float)i / 10.0F;
         UNIT_X[i] = Mth.cos(angle);
         UNIT_Z[i] = Mth.sin(angle);
      }

      ANGELIC_BEAM_RENDER = RenderType.create(
         "thedulling:angelic_beam",
         DefaultVertexFormat.POSITION_COLOR,
         Mode.QUADS,
         256,
         false,
         true,
         CompositeState.builder()
            .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
            .setTransparencyState(new TransparencyStateShard("angelic_beam_transparency", () -> {
               RenderSystem.enableBlend();
               RenderSystem.defaultBlendFunc();
            }, () -> RenderSystem.disableBlend()))
            .setCullState(new CullStateShard(false))
            .setDepthTestState(new DepthTestStateShard("lequal", 515))
            .setWriteMaskState(new WriteMaskStateShard(true, false))
            .createCompositeState(false)
      );
   }

   private static class ClientBeam {
      final UUID id;
      final ResourceLocation dimensionId;
      final double x;
      final double y;
      final double z;
      final float radius;
      final int holdTicks;
      int ageTicks;

      ClientBeam(UUID id, ResourceLocation dimensionId, double x, double y, double z, float radius, int holdTicks, int ageTicks) {
         this.id = id;
         this.dimensionId = dimensionId;
         this.x = x;
         this.y = y;
         this.z = z;
         this.radius = radius;
         this.holdTicks = holdTicks;
         this.ageTicks = ageTicks;
      }

      int totalLifetime() {
         return 5 + this.holdTicks + 5;
      }

      float currentRadius(float partialTick) {
         float visualAge = (float)this.ageTicks + partialTick;
         if (visualAge < 5.0F) {
            return this.radius * AngelicBeamClient.smoothstep(visualAge / 5.0F);
         } else if (visualAge < (float)(5 + this.holdTicks)) {
            return this.radius;
         } else {
            float shrinkAge = visualAge - (float)(5 + this.holdTicks);
            return shrinkAge < 5.0F ? this.radius * (1.0F - AngelicBeamClient.smoothstep(shrinkAge / 5.0F)) : 0.0F;
         }
      }
   }
}
