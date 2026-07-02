package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class OlympianFlameHooks {
   private static final String TAG_OLYMPIAN_FLAME = "thedulling_olympian_flame";
   private static final String TAG_OLYMPIAN_FLAME_STRUCK = "thedulling_olympian_flame_struck";

   private OlympianFlameHooks() {
   }

   public static void onAbstractArrowTick(AbstractArrow arrow) {
      if (!arrow.level().isClientSide()) {
         if (arrow.isAlive()) {
            if (arrow.tickCount <= 1) {
               if (!arrow.shotFromCrossbow()) {
                  CompoundTag data = arrow.getPersistentData();
                  if (!data.getBoolean("thedulling_olympian_flame")) {
                     if (arrow.getOwner() instanceof LivingEntity living) {
                        if (isHoldingOlympianFlameWeapon(living)) {
                           data.putBoolean("thedulling_olympian_flame", true);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void onAbstractArrowHitEntity(AbstractArrow arrow, EntityHitResult hitResult) {
      if (hitResult != null) {
         strikeIfNeeded(arrow, hitResult.getLocation());
      }
   }

   public static void onAbstractArrowHitBlock(AbstractArrow arrow, BlockHitResult hitResult) {
      if (hitResult != null) {
         strikeIfNeeded(arrow, hitResult.getLocation());
      }
   }

   private static void strikeIfNeeded(AbstractArrow arrow, Vec3 pos) {
      if (arrow.level() instanceof ServerLevel level) {
         if (pos != null) {
            CompoundTag data = arrow.getPersistentData();
            if (data.getBoolean("thedulling_olympian_flame")) {
               if (!data.getBoolean("thedulling_olympian_flame_struck")) {
                  data.putBoolean("thedulling_olympian_flame_struck", true);
                  LightningBolt lightning = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level);
                  if (lightning != null) {
                     lightning.moveTo(pos.x, pos.y, pos.z);
                     if (arrow.getOwner() instanceof ServerPlayer serverPlayer) {
                        lightning.setCause(serverPlayer);
                     }

                     level.addFreshEntity(lightning);
                  }
               }
            }
         }
      }
   }

   private static boolean isHoldingOlympianFlameWeapon(LivingEntity living) {
      return hasOlympianFlame(living.getMainHandItem()) || hasOlympianFlame(living.getOffhandItem());
   }

   private static boolean hasOlympianFlame(ItemStack stack) {
      return stack != null && !stack.isEmpty()
         ? EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.OLYMPIAN_FLAME.get(), 0) > 0
         : false;
   }

   public static void markArrow(AbstractArrow arrow, ItemStack weaponStack) {
      if (arrow != null && weaponStack != null && !weaponStack.isEmpty()) {
         if (hasOlympianFlame(weaponStack)) {
            arrow.getPersistentData().putBoolean("thedulling_olympian_flame", true);
         }
      }
   }
}
