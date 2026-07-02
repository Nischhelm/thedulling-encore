package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.GeoBone;

public final class DullCrumbleDeathUtil {
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "stony"));
   private static final int STAGGER_TICKS = 10;
   private static final float FALL_DURATION_TICKS = 14.0F;
   private static final float MAX_DROP = 0.55F;
   private static final float MAX_DRIFT = 0.12F;
   private static final float MAX_PITCH = 95.0F;
   private static final float MAX_ROLL = 120.0F;
   private static final float MAX_YAW = 30.0F;

   private DullCrumbleDeathUtil() {
   }

   public static boolean shouldUseCrumble(LivingEntity living) {
      return living instanceof GeoEntity && living.getType().is(DULL_TAG);
   }

   public static boolean isCrumblingNow(LivingEntity living) {
      return shouldUseCrumble(living) && living.deathTime > 0;
   }

   public static void applyBoneCrumble(PoseStack poseStack, LivingEntity living, GeoBone bone, float partialTick) {
      if (living != null && bone != null) {
         if (isCrumblingNow(living)) {
            String boneName = bone.getName();
            if (boneName == null || boneName.isEmpty()) {
               boneName = "unnamed";
            }

            if (!"root".equalsIgnoreCase(boneName) && !"bb_main".equalsIgnoreCase(boneName)) {
               float death = (float)living.deathTime + partialTick;
               long seed = mixedSeed(living, boneName);
               int delay = (int)Math.floorMod(seed, 11L);
               float t = (death - (float)delay) / 14.0F;
               if (!(t <= 0.0F)) {
                  float progress = easeOutCubic(Mth.clamp(t, 0.0F, 1.0F));
                  float pitch = signed(seed, 1) * 95.0F * (0.35F + 0.65F * unit(seed, 2)) * progress;
                  float roll = signed(seed, 3) * 120.0F * (0.35F + 0.65F * unit(seed, 4)) * progress;
                  float yaw = signed(seed, 5) * 30.0F * (0.35F + 0.65F * unit(seed, 6)) * progress;
                  float drop = (0.18F + 0.55F * unit(seed, 7)) * progress;
                  float driftX = signed(seed, 8) * (0.03F + 0.12F * unit(seed, 9)) * progress;
                  float driftZ = signed(seed, 10) * (0.03F + 0.12F * unit(seed, 11)) * progress;
                  poseStack.translate(driftX, -drop, driftZ);
                  poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
                  poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
                  poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
               }
            }
         }
      }
   }

   private static long mixedSeed(LivingEntity living, String boneName) {
      long seed = living.getUUID().getMostSignificantBits() ^ living.getUUID().getLeastSignificantBits();
      seed ^= (long)boneName.hashCode() * -7046029254386353131L;
      return mix64(seed);
   }

   private static long mix64(long z) {
      z = (z ^ z >>> 33) * -49064778989728563L;
      z = (z ^ z >>> 33) * -4265267296055464877L;
      return z ^ z >>> 33;
   }

   private static float unit(long seed, int salt) {
      long mixed = mix64(seed + (long)salt * -7046029254386353131L);
      return (float)(mixed >>> 40 & 16777215L) / 1.6777215E7F;
   }

   private static float signed(long seed, int salt) {
      return unit(seed, salt) * 2.0F - 1.0F;
   }

   private static float easeOutCubic(float t) {
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }
}
