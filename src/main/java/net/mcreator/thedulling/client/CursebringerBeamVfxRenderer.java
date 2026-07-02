package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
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
public class CursebringerBeamVfxRenderer {
   private static final List<CursebringerBeamVfxRenderer.ChargeInstance> CHARGES = new ArrayList<>();
   private static final List<CursebringerBeamVfxRenderer.BeamInstance> BEAMS = new ArrayList<>();
   private static final int SPHERE_LAT_SEGMENTS = 8;
   private static final int SPHERE_LON_SEGMENTS = 12;
   private static final int CYLINDER_SIDES = 12;

   private CursebringerBeamVfxRenderer() {
   }

   public static void addOrRestartCharge(int entityId, int durationTicks) {
      for (CursebringerBeamVfxRenderer.ChargeInstance inst : CHARGES) {
         if (inst.entityId == entityId) {
            inst.age = 0;
            inst.durationTicks = durationTicks;
            return;
         }
      }

      CHARGES.add(new CursebringerBeamVfxRenderer.ChargeInstance(entityId, durationTicks));
   }

   public static void removeCharge(int entityId) {
      CHARGES.removeIf(inst -> inst.entityId == entityId);
   }

   public static void addBeam(Vec3 from, Vec3 to, int durationTicks) {
      if (durationTicks > 0) {
         BEAMS.add(new CursebringerBeamVfxRenderer.BeamInstance(from, to, durationTicks));
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Iterator<CursebringerBeamVfxRenderer.ChargeInstance> cIt = CHARGES.iterator();

         while (cIt.hasNext()) {
            CursebringerBeamVfxRenderer.ChargeInstance inst = cIt.next();
            inst.age++;
            if (inst.age > inst.durationTicks) {
               cIt.remove();
            }
         }

         Iterator<CursebringerBeamVfxRenderer.BeamInstance> bIt = BEAMS.iterator();

         while (bIt.hasNext()) {
            CursebringerBeamVfxRenderer.BeamInstance inst = bIt.next();
            inst.age++;
            if (inst.age > inst.durationTicks) {
               bIt.remove();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null) {
            if (!CHARGES.isEmpty() || !BEAMS.isEmpty()) {
               PoseStack poseStack = event.getPoseStack();
               Vec3 cam = event.getCamera().getPosition();
               float partialTick = event.getPartialTick();
               BufferSource buffer = mc.renderBuffers().bufferSource();
               VertexConsumer vc = buffer.getBuffer(ThedullingRenderTypes.HEAL_BEAM);
               poseStack.pushPose();
               poseStack.translate(-cam.x, -cam.y, -cam.z);

               for (CursebringerBeamVfxRenderer.ChargeInstance inst : CHARGES) {
                  renderCharge(level, inst, partialTick, poseStack, vc);
               }

               for (CursebringerBeamVfxRenderer.BeamInstance inst : BEAMS) {
                  renderBeam(inst, partialTick, poseStack, vc);
               }

               poseStack.popPose();
               buffer.endBatch(ThedullingRenderTypes.HEAL_BEAM);
            }
         }
      }
   }

   private static void renderCharge(
      ClientLevel level, CursebringerBeamVfxRenderer.ChargeInstance inst, float partialTick, PoseStack poseStack, VertexConsumer vc
   ) {
      Entity entity = level.getEntity(inst.entityId);
      if (entity != null && entity.isAlive()) {
         Vec3 center = lerpPos(entity, partialTick).add(0.0, (double)entity.getBbHeight() * 0.65, 0.0);
         float age = (float)inst.age + partialTick;

         for (int spawnOffset = 0; spawnOffset <= inst.durationTicks; spawnOffset += 8) {
            float local = age - (float)spawnOffset;
            if (!(local < 0.0F) && !(local > 16.0F)) {
               float progress = local / 16.0F;
               float fadeIn = Mth.clamp(local / 4.0F, 0.0F, 1.0F);
               float fadeOut = 1.0F - Mth.clamp((local - 9.0F) / 7.0F, 0.0F, 1.0F);
               float alpha = fadeIn * fadeOut;
               float radiusOuter = Mth.lerp(progress, 2.1F, 0.18F);
               float radiusMid = radiusOuter * 0.74F;
               float radiusInner = radiusOuter * 0.48F;
               drawSphereShell(vc, poseStack, center, radiusOuter, 255, 255, 255, (int)(10.0F * alpha));
               drawSphereShell(vc, poseStack, center, radiusMid, 255, 255, 255, (int)(16.0F * alpha));
               drawSphereShell(vc, poseStack, center, radiusInner, 255, 255, 255, (int)(24.0F * alpha));
            }
         }

         float life = inst.durationTicks <= 0 ? 1.0F : Mth.clamp(age / (float)inst.durationTicks, 0.0F, 1.0F);
         float coreRadius = 0.14F + 0.05F * (float)Math.sin((double)(((float)entity.tickCount + partialTick) * 0.55F)) + 0.05F * life;
         drawSphereShell(vc, poseStack, center, coreRadius, 255, 255, 255, 70);
      }
   }

   private static void renderBeam(CursebringerBeamVfxRenderer.BeamInstance inst, float partialTick, PoseStack poseStack, VertexConsumer vc) {
      float age = (float)inst.age + partialTick;
      float progress = age / (float)inst.durationTicks;
      if (!(progress >= 1.0F)) {
         float alpha;
         if (progress < 0.25F) {
            alpha = progress / 0.25F;
         } else if (progress > 0.7F) {
            alpha = (1.0F - progress) / 0.3F;
         } else {
            alpha = 1.0F;
         }

         alpha = Mth.clamp(alpha, 0.0F, 1.0F);
         drawCylinder(vc, poseStack, inst.from, inst.to, 0.24F, 255, 255, 255, (int)(60.0F * alpha));
         drawCylinder(vc, poseStack, inst.from, inst.to, 0.14F, 255, 255, 255, (int)(120.0F * alpha));
         drawCylinder(vc, poseStack, inst.from, inst.to, 0.07F, 255, 255, 255, (int)(220.0F * alpha));
      }
   }

   private static Vec3 lerpPos(Entity entity, float partialTick) {
      return new Vec3(
         Mth.lerp((double)partialTick, entity.xo, entity.getX()),
         Mth.lerp((double)partialTick, entity.yo, entity.getY()),
         Mth.lerp((double)partialTick, entity.zo, entity.getZ())
      );
   }

   private static void drawSphereShell(VertexConsumer vc, PoseStack poseStack, Vec3 center, float radius, int r, int g, int b, int a) {
      if (!(radius <= 0.001F) && a > 0) {
         Matrix4f pose = poseStack.last().pose();

         for (int lat = 0; lat < 8; lat++) {
            double v0 = (-Math.PI / 2) + Math.PI * (double)lat / 8.0;
            double v1 = (-Math.PI / 2) + Math.PI * (double)(lat + 1) / 8.0;
            double y0 = Math.sin(v0);
            double y1 = Math.sin(v1);
            double rr0 = Math.cos(v0);
            double rr1 = Math.cos(v1);

            for (int lon = 0; lon < 12; lon++) {
               double u0 = (Math.PI * 2) * (double)lon / 12.0;
               double u1 = (Math.PI * 2) * (double)(lon + 1) / 12.0;
               Vec3 p00 = center.add(Math.cos(u0) * rr0 * (double)radius, y0 * (double)radius, Math.sin(u0) * rr0 * (double)radius);
               Vec3 p01 = center.add(Math.cos(u1) * rr0 * (double)radius, y0 * (double)radius, Math.sin(u1) * rr0 * (double)radius);
               Vec3 p11 = center.add(Math.cos(u1) * rr1 * (double)radius, y1 * (double)radius, Math.sin(u1) * rr1 * (double)radius);
               Vec3 p10 = center.add(Math.cos(u0) * rr1 * (double)radius, y1 * (double)radius, Math.sin(u0) * rr1 * (double)radius);
               addDoubleSidedQuad(vc, pose, p00, p01, p11, p10, r, g, b, a);
            }
         }
      }
   }

   private static void drawCylinder(VertexConsumer vc, PoseStack poseStack, Vec3 from, Vec3 to, float radius, int r, int g, int b, int a) {
      if (a > 0 && !(radius <= 0.001F)) {
         Vec3 delta = to.subtract(from);
         double length = delta.length();
         if (!(length < 1.0E-6)) {
            Vec3 dir = delta.scale(1.0 / length);
            Vec3 ref = Math.abs(dir.y) < 0.98 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
            Vec3 right = dir.cross(ref).normalize();
            Vec3 up = right.cross(dir).normalize();
            Matrix4f pose = poseStack.last().pose();

            for (int i = 0; i < 12; i++) {
               double a0 = (Math.PI * 2) * (double)i / 12.0;
               double a1 = (Math.PI * 2) * (double)(i + 1) / 12.0;
               Vec3 ring0 = right.scale(Math.cos(a0) * (double)radius).add(up.scale(Math.sin(a0) * (double)radius));
               Vec3 ring1 = right.scale(Math.cos(a1) * (double)radius).add(up.scale(Math.sin(a1) * (double)radius));
               Vec3 p00 = from.add(ring0);
               Vec3 p01 = from.add(ring1);
               Vec3 p11 = to.add(ring1);
               Vec3 p10 = to.add(ring0);
               addDoubleSidedQuad(vc, pose, p00, p01, p11, p10, r, g, b, a);
            }
         }
      }
   }

   private static void addDoubleSidedQuad(VertexConsumer vc, Matrix4f pose, Vec3 p00, Vec3 p01, Vec3 p11, Vec3 p10, int r, int g, int b, int a) {
      vertex(vc, pose, p00, r, g, b, a);
      vertex(vc, pose, p01, r, g, b, a);
      vertex(vc, pose, p11, r, g, b, a);
      vertex(vc, pose, p10, r, g, b, a);
      vertex(vc, pose, p10, r, g, b, a);
      vertex(vc, pose, p11, r, g, b, a);
      vertex(vc, pose, p01, r, g, b, a);
      vertex(vc, pose, p00, r, g, b, a);
   }

   private static void vertex(VertexConsumer vc, Matrix4f pose, Vec3 pos, int r, int g, int b, int a) {
      vc.vertex(pose, (float)pos.x, (float)pos.y, (float)pos.z).color(r, g, b, a).endVertex();
   }

   private static final class BeamInstance {
      private final Vec3 from;
      private final Vec3 to;
      private final int durationTicks;
      private int age;

      private BeamInstance(Vec3 from, Vec3 to, int durationTicks) {
         this.from = from;
         this.to = to;
         this.durationTicks = durationTicks;
         this.age = 0;
      }
   }

   private static final class ChargeInstance {
      private final int entityId;
      private int age;
      private int durationTicks;

      private ChargeInstance(int entityId, int durationTicks) {
         this.entityId = entityId;
         this.durationTicks = durationTicks;
         this.age = 0;
      }
   }
}
