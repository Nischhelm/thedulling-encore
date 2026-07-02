package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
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
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public class EndingBeamClient {
   private static final List<EndingBeamClient.BeamInstance> BEAMS = new ArrayList<>();

   public static void addBeam(Vec3 origin, Vec3 dir, double length, int durationTicks, int introTicks, int fadeTicks, float thickness) {
      BEAMS.add(new EndingBeamClient.BeamInstance(origin, dir.normalize(), length, durationTicks, introTicks, fadeTicks, thickness));
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Iterator<EndingBeamClient.BeamInstance> it = BEAMS.iterator();

         while (it.hasNext()) {
            EndingBeamClient.BeamInstance beam = it.next();
            beam.age++;
            if (beam.age >= beam.durationTicks) {
               it.remove();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         if (!BEAMS.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.gameRenderer.getMainCamera() != null) {
               Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();
               PoseStack poseStack = event.getPoseStack();
               poseStack.pushPose();
               poseStack.translate(-camPos.x, -camPos.y, -camPos.z);
               BufferSource buffer = mc.renderBuffers().bufferSource();
               VertexConsumer vc = buffer.getBuffer(AdapticonFusionRenderType.fusionReaction());

               for (EndingBeamClient.BeamInstance beam : BEAMS) {
                  renderBeam(poseStack, vc, beam, event.getPartialTick());
               }

               buffer.endBatch(AdapticonFusionRenderType.fusionReaction());
               poseStack.popPose();
            }
         }
      }
   }

   private static void renderBeam(PoseStack poseStack, VertexConsumer vc, EndingBeamClient.BeamInstance beam, float partialTick) {
      float age = (float)beam.age + partialTick;
      float in = beam.introTicks <= 0 ? 1.0F : Mth.clamp(age / (float)beam.introTicks, 0.0F, 1.0F);
      float out = beam.fadeTicks <= 0 ? 1.0F : Mth.clamp(((float)beam.durationTicks - age) / (float)beam.fadeTicks, 0.0F, 1.0F);
      float fade = Math.min(in, out);
      if (!(fade <= 0.001F)) {
         Vec3 dir = beam.direction;
         Vec3 ref = Math.abs(dir.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
         Vec3 right = dir.cross(ref).normalize();
         Vec3 up = right.cross(dir).normalize();
         float pulse = 0.92F + 0.08F * Mth.sin(age * 1.6F);
         Matrix4f pose = poseStack.last().pose();
         Matrix3f normal = poseStack.last().normal();
         renderLayer(
            vc, pose, normal, beam.origin, dir, right, up, (float)beam.length, beam.thickness * 1.75F * pulse, age, 0.34F, 0.06F, 0.52F, 0.1F * fade, 14, 14
         );
         renderLayer(
            vc, pose, normal, beam.origin, dir, right, up, (float)beam.length, beam.thickness * 1.05F * pulse, age, 0.62F, 0.2F, 1.0F, 0.18F * fade, 12, 14
         );
         renderLayer(
            vc, pose, normal, beam.origin, dir, right, up, (float)beam.length, beam.thickness * 0.52F * pulse, age, 0.94F, 0.82F, 1.0F, 0.24F * fade, 10, 14
         );
      }
   }

   private static void renderLayer(
      VertexConsumer vc,
      Matrix4f pose,
      Matrix3f normal,
      Vec3 origin,
      Vec3 dir,
      Vec3 right,
      Vec3 up,
      float length,
      float radius,
      float age,
      float r,
      float g,
      float b,
      float a,
      int ringSegments,
      int lengthSteps
   ) {
      for (int seg = 0; seg < ringSegments; seg++) {
         float ang0 = (float)seg / (float)ringSegments * (float) (Math.PI * 2);
         float ang1 = (float)(seg + 1) / (float)ringSegments * (float) (Math.PI * 2);

         for (int step = 0; step < lengthSteps; step++) {
            float t0 = (float)step / (float)lengthSteps;
            float t1 = (float)(step + 1) / (float)lengthSteps;
            Vec3 p00 = beamPoint(origin, dir, right, up, length, radius, t0, ang0, age);
            Vec3 p10 = beamPoint(origin, dir, right, up, length, radius, t0, ang1, age);
            Vec3 p11 = beamPoint(origin, dir, right, up, length, radius, t1, ang1, age);
            Vec3 p01 = beamPoint(origin, dir, right, up, length, radius, t1, ang0, age);
            putQuad(vc, pose, normal, p00, p10, p11, p01, r, g, b, a);
         }
      }
   }

   private static Vec3 beamPoint(Vec3 origin, Vec3 dir, Vec3 right, Vec3 up, float length, float radius, float t, float angle, float age) {
      float twist = age * 0.55F + t * 7.0F;
      float wobble = 0.08F * Mth.sin(age * 0.9F + t * 11.0F + angle * 2.0F);
      float finalAngle = angle + twist;
      double rr = (double)(radius * (1.0F + wobble));
      Vec3 radial = right.scale((double)Mth.cos(finalAngle) * rr).add(up.scale((double)Mth.sin(finalAngle) * rr));
      Vec3 along = dir.scale((double)(length * t));
      return origin.add(along).add(radial);
   }

   private static void putQuad(VertexConsumer vc, Matrix4f pose, Matrix3f normal, Vec3 p00, Vec3 p10, Vec3 p11, Vec3 p01, float r, float g, float b, float a) {
      vc.vertex(pose, (float)p00.x, (float)p00.y, (float)p00.z)
         .color(r, g, b, a)
         .uv(0.0F, 0.0F)
         .overlayCoords(0)
         .uv2(15728880)
         .normal(normal, 0.0F, 1.0F, 0.0F)
         .endVertex();
      vc.vertex(pose, (float)p10.x, (float)p10.y, (float)p10.z)
         .color(r, g, b, a)
         .uv(1.0F, 0.0F)
         .overlayCoords(0)
         .uv2(15728880)
         .normal(normal, 0.0F, 1.0F, 0.0F)
         .endVertex();
      vc.vertex(pose, (float)p11.x, (float)p11.y, (float)p11.z)
         .color(r, g, b, a)
         .uv(1.0F, 1.0F)
         .overlayCoords(0)
         .uv2(15728880)
         .normal(normal, 0.0F, 1.0F, 0.0F)
         .endVertex();
      vc.vertex(pose, (float)p01.x, (float)p01.y, (float)p01.z)
         .color(r, g, b, a)
         .uv(0.0F, 1.0F)
         .overlayCoords(0)
         .uv2(15728880)
         .normal(normal, 0.0F, 1.0F, 0.0F)
         .endVertex();
   }

   private static final class BeamInstance {
      final Vec3 origin;
      final Vec3 direction;
      final double length;
      final int durationTicks;
      final int introTicks;
      final int fadeTicks;
      final float thickness;
      int age;

      BeamInstance(Vec3 origin, Vec3 direction, double length, int durationTicks, int introTicks, int fadeTicks, float thickness) {
         this.origin = origin;
         this.direction = direction;
         this.length = length;
         this.durationTicks = durationTicks;
         this.introTicks = introTicks;
         this.fadeTicks = fadeTicks;
         this.thickness = thickness;
         this.age = 0;
      }
   }
}
