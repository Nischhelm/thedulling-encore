package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.GeoBone;

public final class DullingRiseSpawnUtil {
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "stony"));
   private static final String CLIENT_SPAWN_START_KEY = "thedulling_client_spawn_anim_start";
   private static final int TOTAL_TICKS = 20;
   private static final int STAGGER_TICKS = 4;
   private static final float RISE_DURATION_TICKS = 6.0F;
   private static final float MAX_RISE = 1.15F;
   private static final float MAX_DRIFT = 0.16F;
   private static final float MAX_PITCH = 85.0F;
   private static final float MAX_ROLL = 110.0F;
   private static final float MAX_YAW = 25.0F;

   private DullingRiseSpawnUtil() {
   }

   public static boolean shouldUseRise(LivingEntity living) {
      return living instanceof GeoEntity && living.getType().is(DULL_TAG);
   }

   public static boolean isRisingNow(LivingEntity living) {
      if (!shouldUseRise(living)) {
         return false;
      } else if (living.deathTime > 0) {
         return false;
      } else {
         return !living.level().isClientSide() ? false : getClientSpawnAge(living, 0.0F) < 20.0F;
      }
   }

   public static void applyBoneRise(PoseStack poseStack, LivingEntity living, GeoBone bone, float partialTick) {
      if (living != null && bone != null) {
         if (isRisingNow(living)) {
            String boneName = bone.getName();
            if (boneName == null || boneName.isEmpty()) {
               boneName = "unnamed";
            }

            if (!"root".equalsIgnoreCase(boneName) && !"bb_main".equalsIgnoreCase(boneName)) {
               float age = getClientSpawnAge(living, partialTick);
               long seed = mixedSeed(living, boneName);
               int delay = (int)Math.floorMod(seed, 5L);
               float t = (age - (float)delay) / 6.0F;
               if (t <= 0.0F) {
                  t = 0.0F;
               }

               float progress = easeOutCubic(Mth.clamp(t, 0.0F, 1.0F));
               float inv = 1.0F - progress;
               float pitch = signed(seed, 1) * 85.0F * (0.35F + 0.65F * unit(seed, 2)) * inv;
               float roll = signed(seed, 3) * 110.0F * (0.35F + 0.65F * unit(seed, 4)) * inv;
               float yaw = signed(seed, 5) * 25.0F * (0.35F + 0.65F * unit(seed, 6)) * inv;
               float rise = (0.2F + 1.15F * unit(seed, 7)) * inv;
               float driftX = signed(seed, 8) * (0.03F + 0.16F * unit(seed, 9)) * inv;
               float driftZ = signed(seed, 10) * (0.03F + 0.16F * unit(seed, 11)) * inv;
               poseStack.translate(driftX, -rise, driftZ);
               poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
               poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
               poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
            }
         }
      }
   }

   private static float getClientSpawnAge(LivingEntity living, float partialTick) {
      CompoundTag tag = living.getPersistentData();
      long now = living.level().getGameTime();
      if (!tag.contains("thedulling_client_spawn_anim_start")) {
         tag.putLong("thedulling_client_spawn_anim_start", now);
      }

      return (float)(now - tag.getLong("thedulling_client_spawn_anim_start")) + partialTick;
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
