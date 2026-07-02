package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.mcreator.thedulling.entity.HearthwalkerEntity;
import net.mcreator.thedulling.entity.model.HearthwalkerModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class HearthwalkerRenderer extends GeoEntityRenderer<HearthwalkerEntity> {
   private static final String BONE_MIDDLE = "middle";
   private static final String BONE_LOWER = "lower";
   private static final HearthwalkerRenderer.LocatorPoint[] MIDDLE_EXHAUSTS = new HearthwalkerRenderer.LocatorPoint[]{
      new HearthwalkerRenderer.LocatorPoint("flame_exhaust_1", -12.0, 173.0, -5.0),
      new HearthwalkerRenderer.LocatorPoint("flame_exhaust_2", 12.0, 173.0, -5.0),
      new HearthwalkerRenderer.LocatorPoint("flame_exhaust_3", -14.0, 141.0, 3.0),
      new HearthwalkerRenderer.LocatorPoint("flame_exhaust_4", 14.0, 141.0, 3.0)
   };
   private static final HearthwalkerRenderer.LocatorPoint[] LOWER_EXHAUSTS = new HearthwalkerRenderer.LocatorPoint[]{
      new HearthwalkerRenderer.LocatorPoint("flame_exhaust_5", -14.0, 146.0, 26.0),
      new HearthwalkerRenderer.LocatorPoint("flame_exhaust_6", 14.0, 146.0, 26.0),
      new HearthwalkerRenderer.LocatorPoint("flame_exhaust_7", -13.0, 136.0, 42.0),
      new HearthwalkerRenderer.LocatorPoint("flame_exhaust_8", 13.0, 136.0, 42.0)
   };
   private final Map<Integer, Integer> lastMiddleSmokeTickByEntity = new HashMap<>();
   private final Map<Integer, Integer> lastLowerSmokeTickByEntity = new HashMap<>();

   public HearthwalkerRenderer(Context renderManager) {
      super(renderManager, new HearthwalkerModel());
      this.shadowRadius = 3.0F;
   }

   public RenderType getRenderType(HearthwalkerEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void preRender(
      PoseStack poseStack,
      HearthwalkerEntity entity,
      BakedGeoModel model,
      MultiBufferSource bufferSource,
      VertexConsumer buffer,
      boolean isReRender,
      float partialTick,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha
   ) {
      float scale = 1.0F;
      this.scaleHeight = scale;
      this.scaleWidth = scale;
      super.preRender(poseStack, entity, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
   }

   public void renderRecursively(
      PoseStack poseStack,
      HearthwalkerEntity entity,
      GeoBone bone,
      RenderType renderType,
      MultiBufferSource bufferSource,
      VertexConsumer buffer,
      boolean isReRender,
      float partialTick,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha
   ) {
      if (!isReRender) {
         String boneName = bone.getName();
         if ("middle".equals(boneName)) {
            this.maybeEmitExhaustSmoke(entity, MIDDLE_EXHAUSTS, this.lastMiddleSmokeTickByEntity, partialTick);
         } else if ("lower".equals(boneName)) {
            this.maybeEmitExhaustSmoke(entity, LOWER_EXHAUSTS, this.lastLowerSmokeTickByEntity, partialTick);
         }
      }

      super.renderRecursively(
         poseStack, entity, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha
      );
   }

   private void maybeEmitExhaustSmoke(
      HearthwalkerEntity entity, HearthwalkerRenderer.LocatorPoint[] locators, Map<Integer, Integer> lastSmokeTickByEntity, float partialTick
   ) {
      if (entity != null && entity.isAlive() && !entity.isDeadOrDying()) {
         if (entity.level().isClientSide) {
            Minecraft minecraft = Minecraft.getInstance();
            if (!minecraft.isPaused()) {
               int entityId = entity.getId();
               int tick = entity.tickCount;
               Integer lastTick = lastSmokeTickByEntity.get(entityId);
               if (lastTick == null || lastTick != tick) {
                  lastSmokeTickByEntity.put(entityId, tick);
                  if (entity.getRandom().nextInt(9) == 0) {
                     HearthwalkerRenderer.LocatorPoint locator = locators[entity.getRandom().nextInt(locators.length)];
                     Vec3 world = this.locatorToWorld(entity, locator, partialTick);
                     double vx = (entity.getRandom().nextDouble() - 0.5) * 0.018;
                     double vy = 0.025 + entity.getRandom().nextDouble() * 0.035;
                     double vz = (entity.getRandom().nextDouble() - 0.5) * 0.018;
                     entity.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, world.x, world.y, world.z, vx, vy, vz);
                  }
               }
            }
         }
      }
   }

   private Vec3 locatorToWorld(HearthwalkerEntity entity, HearthwalkerRenderer.LocatorPoint locator, float partialTick) {
      double localX = locator.modelX / 16.0;
      double localY = locator.modelY / 16.0;
      double localZ = locator.modelZ / 16.0;
      double baseX = Mth.lerp((double)partialTick, entity.xOld, entity.getX());
      double baseY = Mth.lerp((double)partialTick, entity.yOld, entity.getY());
      double baseZ = Mth.lerp((double)partialTick, entity.zOld, entity.getZ());
      float bodyYaw = Mth.lerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
      double yawRad = Math.toRadians((double)(-bodyYaw));
      double sin = Math.sin(yawRad);
      double cos = Math.cos(yawRad);
      double worldX = baseX + localX * cos - localZ * sin;
      double worldZ = baseZ + localX * sin + localZ * cos;
      double worldY = baseY + localY;
      return new Vec3(worldX, worldY, worldZ);
   }

   protected float getDeathMaxRotation(HearthwalkerEntity entityLivingBaseIn) {
      return 0.0F;
   }

   private static final class LocatorPoint {
      private final String name;
      private final double modelX;
      private final double modelY;
      private final double modelZ;

      private LocatorPoint(String name, double modelX, double modelY, double modelZ) {
         this.name = name;
         this.modelX = modelX;
         this.modelY = modelY;
         this.modelZ = modelZ;
      }
   }
}
