package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;

public final class VolantPowerHooks {
   private static final String TAG_BOOSTED = "thedulling_volant_power_boosted";
   private static final double VELOCITY_MULTIPLIER = 1.2;

   private VolantPowerHooks() {
   }

   public static void onAbstractArrowTick(AbstractArrow arrow) {
      if (!arrow.level().isClientSide()) {
         if (arrow.isAlive()) {
            CompoundTag data = arrow.getPersistentData();
            if (!data.getBoolean("thedulling_volant_power_boosted")) {
               if (!arrow.shotFromCrossbow()) {
                  if (arrow.tickCount <= 1) {
                     if (arrow.getOwner() instanceof LivingEntity living) {
                        if (isHoldingVolantPowerWeapon(living)) {
                           Vec3 motion = arrow.getDeltaMovement();
                           if (motion.lengthSqr() <= 1.0E-7) {
                              data.putBoolean("thedulling_volant_power_boosted", true);
                           } else {
                              arrow.setDeltaMovement(motion.scale(1.2));
                              data.putBoolean("thedulling_volant_power_boosted", true);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean isHoldingVolantPowerWeapon(LivingEntity living) {
      return hasVolantPower(living.getMainHandItem()) || hasVolantPower(living.getOffhandItem());
   }

   public static boolean hasVolantPower(ItemStack stack) {
      return stack != null && !stack.isEmpty()
         ? EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.VOLANT_POWER.get(), 0) > 0
         : false;
   }

   public static void applyDirectVelocityBonus(AbstractArrow arrow, ItemStack weaponStack) {
      if (arrow != null && weaponStack != null && !weaponStack.isEmpty()) {
         if (hasVolantPower(weaponStack)) {
            CompoundTag data = arrow.getPersistentData();
            if (!data.getBoolean("thedulling_volant_power_boosted")) {
               Vec3 motion = arrow.getDeltaMovement();
               if (motion.lengthSqr() > 1.0E-7) {
                  arrow.setDeltaMovement(motion.scale(1.2));
               }

               data.putBoolean("thedulling_volant_power_boosted", true);
            }
         }
      }
   }
}
