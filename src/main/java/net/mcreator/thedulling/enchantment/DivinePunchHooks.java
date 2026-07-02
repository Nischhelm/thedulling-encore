package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class DivinePunchHooks {
   private static final String TAG_DIVINE_PUNCH = "thedulling_divine_punch";
   private static final double BURST_RADIUS = 2.0;
   private static final double BURST_STRENGTH = 0.9;
   private static final double BURST_UPWARD = 0.18;

   private DivinePunchHooks() {
   }

   public static void onAbstractArrowTick(AbstractArrow arrow) {
      if (!arrow.level().isClientSide()) {
         if (arrow.isAlive()) {
            if (arrow.tickCount <= 1) {
               if (!arrow.shotFromCrossbow()) {
                  CompoundTag data = arrow.getPersistentData();
                  if (!data.getBoolean("thedulling_divine_punch")) {
                     if (arrow.getOwner() instanceof LivingEntity living) {
                        if (isHoldingDivinePunchWeapon(living)) {
                           data.putBoolean("thedulling_divine_punch", true);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void onAbstractArrowHitEntity(AbstractArrow arrow, EntityHitResult hitResult) {
      if (!arrow.level().isClientSide()) {
         if (hitResult != null) {
            CompoundTag data = arrow.getPersistentData();
            if (data.getBoolean("thedulling_divine_punch")) {
               Entity victim = hitResult.getEntity();
               if (victim != null && victim.isAlive()) {
                  Vec3 center = victim.position();

                  for (Entity other : arrow.level()
                     .getEntities(
                        arrow,
                        victim.getBoundingBox().inflate(2.0),
                        e -> e != null && e.isAlive() && e != arrow && e != victim && !e.isSpectator() && e.isPushable()
                     )) {
                     Vec3 delta = other.position().subtract(center);
                     double dx = delta.x;
                     double dz = delta.z;
                     double horizontalLen = Math.sqrt(dx * dx + dz * dz);
                     if (horizontalLen < 1.0E-4) {
                        Vec3 fallback = arrow.getDeltaMovement();
                        dx = fallback.x;
                        dz = fallback.z;
                        horizontalLen = Math.sqrt(dx * dx + dz * dz);
                        if (horizontalLen < 1.0E-4) {
                           continue;
                        }
                     }

                     dx /= horizontalLen;
                     dz /= horizontalLen;
                     other.push(dx * 0.9, 0.18, dz * 0.9);
                     other.hurtMarked = true;
                  }
               }
            }
         }
      }
   }

   private static boolean isHoldingDivinePunchWeapon(LivingEntity living) {
      return hasDivinePunch(living.getMainHandItem()) || hasDivinePunch(living.getOffhandItem());
   }

   private static boolean hasDivinePunch(ItemStack stack) {
      return stack != null && !stack.isEmpty()
         ? EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.DIVINE_PUNCH.get(), 0) > 0
         : false;
   }
}
