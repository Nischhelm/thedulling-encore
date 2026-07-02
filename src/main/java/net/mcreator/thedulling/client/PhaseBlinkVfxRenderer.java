package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public class PhaseBlinkVfxRenderer {
   private static final List<PhaseBlinkVfxRenderer.PhaseBlinkInstance> INSTANCES = new ArrayList<>();
   private static final int LAT_SEGMENTS = 10;
   private static final int LON_SEGMENTS = 16;
   private static final float[][][] UNIT_SPHERE = new float[11][17][3];

   public static void spawn(Vec3 pos, float maxRadius, int durationTicks) {
      INSTANCES.add(new PhaseBlinkVfxRenderer.PhaseBlinkInstance(pos, maxRadius, Math.max(1, durationTicks)));
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (!mc.isPaused()) {
            Iterator<PhaseBlinkVfxRenderer.PhaseBlinkInstance> it = INSTANCES.iterator();

            while (it.hasNext()) {
               PhaseBlinkVfxRenderer.PhaseBlinkInstance inst = it.next();
               inst.age++;
               if (inst.age > inst.durationTicks) {
                  it.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         if (!INSTANCES.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.player != null) {
               PoseStack poseStack = event.getPoseStack();
               Vec3 camPos = event.getCamera().getPosition();
               RenderType renderType = RenderType.lightning();
               BufferSource buffer = mc.renderBuffers().bufferSource();
               VertexConsumer vc = buffer.getBuffer(renderType);

               for (PhaseBlinkVfxRenderer.PhaseBlinkInstance inst : INSTANCES) {
                  float partial = event.getPartialTick();
                  float progress = ((float)inst.age + partial) / (float)inst.durationTicks;
                  progress = Mth.clamp(progress, 0.0F, 1.0F);
                  float expand = 1.0F - (float)Math.pow((double)(1.0F - progress), 3.0);
                  float fade = 1.0F - progress;
                  fade *= fade;
                  float outerRadius = Mth.lerp(expand, 0.1F, inst.maxRadius);
                  int aOuter = Mth.clamp((int)(fade * 140.0F), 0, 255);
                  int aMid = Mth.clamp((int)(fade * 95.0F), 0, 255);
                  int aInner = Mth.clamp((int)(fade * 60.0F), 0, 255);
                  poseStack.pushPose();
                  poseStack.translate(inst.pos.x - camPos.x, inst.pos.y - camPos.y, inst.pos.z - camPos.z);
                  renderSphereShell(poseStack, vc, outerRadius, 170, 60, 255, aOuter);
                  renderSphereShell(poseStack, vc, outerRadius * 0.78F, 205, 120, 255, aMid);
                  renderSphereShell(poseStack, vc, outerRadius * 0.56F, 240, 200, 255, aInner);
                  poseStack.popPose();
               }

               buffer.endBatch(renderType);
            }
         }
      }
   }

   private static void renderSphereShell(PoseStack poseStack, VertexConsumer vc, float radius, int r, int g, int b, int a) {
      Matrix4f mat = poseStack.last().pose();

      for (int lat = 0; lat < 10; lat++) {
         for (int lon = 0; lon < 16; lon++) {
            float[] p00 = UNIT_SPHERE[lat][lon];
            float[] p01 = UNIT_SPHERE[lat][lon + 1];
            float[] p11 = UNIT_SPHERE[lat + 1][lon + 1];
            float[] p10 = UNIT_SPHERE[lat + 1][lon];
            addDoubleSidedQuad(
               mat,
               vc,
               p00[0] * radius,
               p00[1] * radius,
               p00[2] * radius,
               p01[0] * radius,
               p01[1] * radius,
               p01[2] * radius,
               p11[0] * radius,
               p11[1] * radius,
               p11[2] * radius,
               p10[0] * radius,
               p10[1] * radius,
               p10[2] * radius,
               r,
               g,
               b,
               a
            );
         }
      }
   }

   private static void addDoubleSidedQuad(
      Matrix4f mat,
      VertexConsumer vc,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      float x4,
      float y4,
      float z4,
      int r,
      int g,
      int b,
      int a
   ) {
      vc.vertex(mat, x1, y1, z1).color(r, g, b, a).endVertex();
      vc.vertex(mat, x2, y2, z2).color(r, g, b, a).endVertex();
      vc.vertex(mat, x3, y3, z3).color(r, g, b, a).endVertex();
      vc.vertex(mat, x4, y4, z4).color(r, g, b, a).endVertex();
      vc.vertex(mat, x4, y4, z4).color(r, g, b, a).endVertex();
      vc.vertex(mat, x3, y3, z3).color(r, g, b, a).endVertex();
      vc.vertex(mat, x2, y2, z2).color(r, g, b, a).endVertex();
      vc.vertex(mat, x1, y1, z1).color(r, g, b, a).endVertex();
   }

   static {
      for (int lat = 0; lat <= 10; lat++) {
         float v = (float)lat / 10.0F;
         double theta = (-Math.PI / 2) + Math.PI * (double)v;
         float y = (float)Math.sin(theta);
         float ring = (float)Math.cos(theta);

         for (int lon = 0; lon <= 16; lon++) {
            float u = (float)lon / 16.0F;
            double phi = (Math.PI * 2) * (double)u;
            float x = ring * (float)Math.cos(phi);
            float z = ring * (float)Math.sin(phi);
            UNIT_SPHERE[lat][lon][0] = x;
            UNIT_SPHERE[lat][lon][1] = y;
            UNIT_SPHERE[lat][lon][2] = z;
         }
      }
   }

   private static class PhaseBlinkInstance {
      private final Vec3 pos;
      private final float maxRadius;
      private final int durationTicks;
      private int age;

      private PhaseBlinkInstance(Vec3 pos, float maxRadius, int durationTicks) {
         this.pos = pos;
         this.maxRadius = maxRadius;
         this.durationTicks = durationTicks;
         this.age = 0;
      }
   }
}
