package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class WarpLoyaltyHooks {
   private static final String TAG_DONE = "thedulling_warp_loyalty_done";

   private WarpLoyaltyHooks() {
   }

   public static void tryWarpReturn(ThrownTrident trident, ItemStack pickupItem) {
      if (trident != null && pickupItem != null && !pickupItem.isEmpty()) {
         if (!trident.level().isClientSide()) {
            if (trident.level() instanceof ServerLevel level) {
               if (!trident.getPersistentData().getBoolean("thedulling_warp_loyalty_done")) {
                  int levelEnchant = EnchantmentHelper.getEnchantments(pickupItem).getOrDefault(ThedullingModEnchantments.WARP_LOYALTY.get(), 0);
                  if (levelEnchant > 0) {
                     if (trident.getOwner() instanceof ServerPlayer player) {
                        if (player.isAlive() && !player.isSpectator()) {
                           trident.getPersistentData().putBoolean("thedulling_warp_loyalty_done", true);
                           level.sendParticles(ParticleTypes.PORTAL, trident.getX(), trident.getY() + 0.2, trident.getZ(), 32, 0.2, 0.2, 0.2, 0.15);
                           level.playSound(null, trident.getX(), trident.getY(), trident.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
                           ItemStack toInsert = pickupItem.copy();
                           boolean inserted = player.getInventory().add(toInsert);
                           player.containerMenu.broadcastChanges();
                           level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 32, 0.3, 0.5, 0.3, 0.15);
                           level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
                           if (!inserted || !toInsert.isEmpty()) {
                              ItemEntity leftover = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), toInsert);
                              leftover.setDefaultPickUpDelay();
                              level.addFreshEntity(leftover);
                           }

                           trident.discard();
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
