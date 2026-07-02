package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.registries.ForgeRegistries;

public final class VitalPiercingHooks {
   private static final String TAG_VITAL_PIERCING = "thedulling_vital_piercing";

   private VitalPiercingHooks() {
   }

   public static void onAbstractArrowTick(AbstractArrow arrow) {
      if (!arrow.level().isClientSide()) {
         if (arrow.isAlive()) {
            if (arrow.tickCount <= 1) {
               if (arrow.shotFromCrossbow()) {
                  if (arrow.getOwner() instanceof LivingEntity living) {
                     if (isHoldingVitalPiercingWeapon(living)) {
                        arrow.getPersistentData().putBoolean("thedulling_vital_piercing", true);
                        if (arrow.getPierceLevel() < 5) {
                           arrow.setPierceLevel((byte)5);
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
         if (isVitalPiercing(arrow)) {
            if (hitResult != null) {
               if (hitResult.getEntity() instanceof LivingEntity living) {
                  MobEffect bleeding = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "bleeding"));
                  if (bleeding != null) {
                     living.addEffect(new MobEffectInstance(bleeding, 200, 0, false, false, true));
                  }
               }
            }
         }
      }
   }

   public static boolean isVitalPiercing(AbstractArrow arrow) {
      return arrow != null && arrow.getPersistentData().getBoolean("thedulling_vital_piercing");
   }

   private static boolean isHoldingVitalPiercingWeapon(LivingEntity living) {
      return hasVitalPiercing(living.getMainHandItem()) || hasVitalPiercing(living.getOffhandItem());
   }

   private static boolean hasVitalPiercing(ItemStack stack) {
      return stack != null && !stack.isEmpty()
         ? EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.VITAL_PIERCING.get(), 0) > 0
         : false;
   }

   public static void markArrow(AbstractArrow arrow, ItemStack weaponStack) {
      if (arrow != null && weaponStack != null && !weaponStack.isEmpty()) {
         if (hasVitalPiercing(weaponStack)) {
            arrow.getPersistentData().putBoolean("thedulling_vital_piercing", true);
         }
      }
   }
}
