package net.mcreator.thedulling.enchantment;

import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class ArrowStormHooks {
   private static final String TAG_PRIMARY = "thedulling_arrow_storm_primary";
   private static final String TAG_DUPLICATE = "thedulling_arrow_storm_duplicate";
   private static final String TAG_SPLIT_DONE = "thedulling_arrow_storm_split_done";
   private static final float SPLIT_ANGLE_DEGREES = 10.0F;
   private static final double SPLIT_TRIGGER_DISTANCE = 2.0;
   private static final double SIDE_OFFSET = 0.18;

   private ArrowStormHooks() {
   }

   public static int getEffectiveMultishotLevel(ItemStack stack) {
      int vanilla = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MULTISHOT, stack);
      return vanilla > 0 ? vanilla : EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.ARROW_STORM.get(), stack);
   }

   public static void onAbstractArrowTick(AbstractArrow arrow) {
      if (arrow.level() instanceof ServerLevel level) {
         if (arrow.isAlive()) {
            if (!arrow.onGround()) {
               CompoundTag data = arrow.getPersistentData();
               if (!data.getBoolean("thedulling_arrow_storm_duplicate")) {
                  if (!data.getBoolean("thedulling_arrow_storm_primary")) {
                     if (!shouldBecomeArrowStormPrimary(arrow)) {
                        return;
                     }

                     data.putBoolean("thedulling_arrow_storm_primary", true);
                  }

                  if (!data.getBoolean("thedulling_arrow_storm_split_done")) {
                     Vec3 velocity = arrow.getDeltaMovement();
                     double speed = velocity.length();
                     if (!(speed < 0.1)) {
                        Vec3 direction = velocity.normalize();
                        double scanDistance = Math.max(2.0, speed);
                        Vec3 start = arrow.position();
                        Vec3 end = start.add(direction.scale(scanDistance));
                        AABB box = arrow.getBoundingBox().expandTowards(direction.scale(scanDistance)).inflate(0.75);
                        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, arrow, start, end, box, target -> canSplitToward(arrow, target));
                        if (hit != null) {
                           if (!(arrow.distanceToSqr(hit.getEntity()) > 6.25)) {
                              data.putBoolean("thedulling_arrow_storm_split_done", true);
                              spawnDuplicate(arrow, velocity.yRot((float)Math.toRadians(10.0)), true);
                              spawnDuplicate(arrow, velocity.yRot((float)Math.toRadians(-10.0)), false);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean shouldBecomeArrowStormPrimary(AbstractArrow arrow) {
      if (arrow.tickCount > 5) {
         return false;
      } else if (!arrow.shotFromCrossbow()) {
         return false;
      } else {
         return arrow.getOwner() instanceof LivingEntity living ? isHoldingArrowStormCrossbow(living) : false;
      }
   }

   private static boolean isHoldingArrowStormCrossbow(LivingEntity living) {
      for (InteractionHand hand : InteractionHand.values()) {
         ItemStack stack = living.getItemInHand(hand);
         if (EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.ARROW_STORM.get(), stack) > 0) {
            return true;
         }
      }

      return false;
   }

   private static boolean canSplitToward(AbstractArrow arrow, Entity target) {
      if (target == null || !target.isAlive()) {
         return false;
      } else if (target == arrow) {
         return false;
      } else if (target == arrow.getOwner()) {
         return false;
      } else {
         return target.isSpectator() ? false : target.isPickable();
      }
   }

   private static void spawnDuplicate(AbstractArrow original, Vec3 newVelocity, boolean left) {
      if (original.level() instanceof ServerLevel level) {
         if (original.getType().create(level) instanceof AbstractArrow copy) {
            CompoundTag tag = new CompoundTag();
            original.saveWithoutId(tag);
            tag.remove("UUID");
            copy.load(tag);
            copy.setUUID(UUID.randomUUID());
            copy.setOwner(original.getOwner());
            copy.setBaseDamage(original.getBaseDamage());
            copy.setKnockback(original.getKnockback());
            copy.setPierceLevel(original.getPierceLevel());
            copy.setCritArrow(original.isCritArrow());
            copy.setShotFromCrossbow(original.shotFromCrossbow());
            copy.pickup = Pickup.CREATIVE_ONLY;
            CompoundTag data = copy.getPersistentData();
            data.putBoolean("thedulling_arrow_storm_duplicate", true);
            data.putBoolean("thedulling_arrow_storm_split_done", true);
            data.remove("thedulling_arrow_storm_primary");
            Vec3 dir = newVelocity.normalize();
            Vec3 side = new Vec3(-dir.z, 0.0, dir.x);
            if (side.lengthSqr() > 1.0E-7) {
               side = side.normalize().scale(left ? 0.18 : -0.18);
            } else {
               side = Vec3.ZERO;
            }

            copy.moveTo(
               original.getX() + side.x,
               original.getY() + (double)original.getBbHeight() * 0.15,
               original.getZ() + side.z,
               original.getYRot(),
               original.getXRot()
            );
            copy.setDeltaMovement(newVelocity);
            ProjectileUtil.rotateTowardsMovement(copy, 1.0F);
            level.addFreshEntity(copy);
         }
      }
   }
}
