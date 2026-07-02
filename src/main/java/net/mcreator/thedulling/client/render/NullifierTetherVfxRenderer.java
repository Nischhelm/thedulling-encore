package net.mcreator.thedulling.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Optional;
import java.util.UUID;
import net.mcreator.thedulling.entity.NullifierTetherVfxEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class NullifierTetherVfxRenderer extends EntityRenderer<NullifierTetherVfxEntity> {
   private static final int SEGMENTS = 18;

   public NullifierTetherVfxRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(NullifierTetherVfxEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      Entity nullifier = findClientEntityByUUID(entity, entity.getNullifierUUID());
      Entity heart = findClientEntityByUUID(entity, entity.getHeartUUID());
      if (nullifier != null && heart != null) {
         Vec3 origin = entity.getPosition(partialTick);
         Vec3 start = nullifier.getPosition(partialTick).add(0.0, (double)nullifier.getBbHeight() * 0.52, 0.0);
         Vec3 end = heart.getPosition(partialTick).add(0.0, (double)heart.getBbHeight() * 0.5, 0.0);
         Vec3 localStart = start.subtract(origin);
         Vec3 localEnd = end.subtract(origin);
         VertexConsumer consumer = buffer.getBuffer(ShadowOrbRenderType.shadowOrb());
         drawTendril(poseStack, consumer, localStart, localEnd, 0.16F, (float)entity.tickCount + partialTick);
         super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
      }
   }

   private static Entity findClientEntityByUUID(NullifierTetherVfxEntity tether, Optional<UUID> uuidOptional) {
      if (!uuidOptional.isPresent()) {
         return null;
      } else if (tether.level() instanceof ClientLevel clientLevel) {
         UUID var6 = uuidOptional.get();

         for (Entity entity : clientLevel.entitiesForRendering()) {
            if (var6.equals(entity.getUUID())) {
               return entity;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static void drawTendril(PoseStack poseStack, VertexConsumer consumer, Vec3 from, Vec3 to, float baseRadius, float time) {
      Vec3 axis = to.subtract(from);
      if (!(axis.lengthSqr() < 1.0E-4)) {
         double length = axis.length();
         Vec3 forward = axis.normalize();
         Vec3 up = Math.abs(forward.y) > 0.92 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
         Vec3 sideA = forward.cross(up).normalize();
         Vec3 sideB = forward.cross(sideA).normalize();
         Matrix4f matrix = poseStack.last().pose();
         int lengthSteps = Math.max(8, Mth.ceil(length * 4.0));

         for (int i = 0; i < lengthSteps; i++) {
            float t0 = (float)i / (float)lengthSteps;
            float t1 = (float)(i + 1) / (float)lengthSteps;
            Vec3 center0 = from.add(axis.scale((double)t0));
            Vec3 center1 = from.add(axis.scale((double)t1));

            for (int s = 0; s < 18; s++) {
               float a0 = (float)s / 18.0F * (float) (Math.PI * 2);
               float a1 = (float)(s + 1) / 18.0F * (float) (Math.PI * 2);
               Vec3 p00 = tendrilPoint(center0, sideA, sideB, baseRadius, a0, t0, time);
               Vec3 p01 = tendrilPoint(center0, sideA, sideB, baseRadius, a1, t0, time);
               Vec3 p10 = tendrilPoint(center1, sideA, sideB, baseRadius, a0, t1, time);
               Vec3 p11 = tendrilPoint(center1, sideA, sideB, baseRadius, a1, t1, time);
               float alpha0 = tendrilAlpha(t0);
               float alpha1 = tendrilAlpha(t1);
               addVertex(consumer, matrix, p00, 0.005F, 0.005F, 0.006F, alpha0);
               addVertex(consumer, matrix, p10, 0.015F, 0.015F, 0.018F, alpha1);
               addVertex(consumer, matrix, p11, 0.015F, 0.015F, 0.018F, alpha1);
               addVertex(consumer, matrix, p01, 0.005F, 0.005F, 0.006F, alpha0);
            }
         }
      }
   }

   private static Vec3 tendrilPoint(Vec3 center, Vec3 sideA, Vec3 sideB, float baseRadius, float angle, float lengthT, float time) {
      float waveA = Mth.sin(angle * 5.0F + lengthT * 18.0F - time * 2.7F);
      float waveB = Mth.sin(angle * 9.0F - lengthT * 26.0F + time * 4.1F);
      float waveC = Mth.sin(lengthT * 34.0F + time * 1.9F);
      float ripple = 1.0F + waveA * 0.18F + waveB * 0.1F + waveC * 0.07F;
      float radius = baseRadius * ripple;
      Vec3 radial = sideA.scale(Math.cos((double)angle) * (double)radius).add(sideB.scale(Math.sin((double)angle) * (double)radius));
      return center.add(radial);
   }

   private static float tendrilAlpha(float t) {
      float edgeFade = Mth.sin(t * (float) Math.PI);
      return 0.72F * Mth.clamp(edgeFade * 1.45F, 0.25F, 1.0F);
   }

   private static void addVertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, float r, float g, float b, float a) {
      consumer.vertex(matrix, (float)pos.x, (float)pos.y, (float)pos.z).color(r, g, b, a).endVertex();
   }

   public boolean shouldRender(NullifierTetherVfxEntity entity, Frustum frustum, double camX, double camY, double camZ) {
      return true;
   }

   public ResourceLocation getTextureLocation(NullifierTetherVfxEntity entity) {
      return InventoryMenu.BLOCK_ATLAS;
   }
}
