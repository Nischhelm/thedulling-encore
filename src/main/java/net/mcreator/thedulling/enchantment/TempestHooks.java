package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.EntityHitResult;

public final class TempestHooks {
   private static final String TAG_TEMPEST_STRUCK = "thedulling_tempest_struck";

   private TempestHooks() {
   }

   public static void onTridentHitEntity(ThrownTrident trident, EntityHitResult hitResult, ItemStack pickupItem) {
      if (trident != null && hitResult != null && pickupItem != null && !pickupItem.isEmpty()) {
         if (!trident.level().isClientSide()) {
            if (trident.level() instanceof ServerLevel level) {
               if (!trident.getPersistentData().getBoolean("thedulling_tempest_struck")) {
                  int tempest = EnchantmentHelper.getEnchantments(pickupItem).getOrDefault(ThedullingModEnchantments.TEMPEST.get(), 0);
                  if (tempest > 0) {
                     trident.getPersistentData().putBoolean("thedulling_tempest_struck", true);
                     Entity hit = hitResult.getEntity();
                     if (hit != null) {
                        LightningBolt lightning = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level);
                        if (lightning != null) {
                           lightning.moveTo(hit.getX(), hit.getY(), hit.getZ());
                           if (trident.getOwner() instanceof ServerPlayer serverPlayer) {
                              lightning.setCause(serverPlayer);
                           }

                           level.addFreshEntity(lightning);
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
