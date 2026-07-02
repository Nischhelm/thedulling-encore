package net.mcreator.thedulling.event;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.item.AbbotShieldItem;
import net.mcreator.thedulling.world.RodOfEarthWaveManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class AbbotShieldEvents {
   private static final Map<UUID, Boolean> PREV_ABBOT_COOLDOWN = new HashMap<>();
   private static final Map<UUID, Integer> RECENT_ABBOT_BLOCK_WINDOW = new HashMap<>();

   private static boolean isUsingAbbotShield(LivingEntity living) {
      if (living != null && living.isUsingItem()) {
         ItemStack using = living.getUseItem();
         return !using.isEmpty() && using.getItem() instanceof AbbotShieldItem;
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void onShieldBlock(ShieldBlockEvent event) {
      LivingEntity blocker = event.getEntity();
      if (blocker != null && !blocker.level().isClientSide()) {
         if (isUsingAbbotShield(blocker)) {
            if (blocker instanceof ServerPlayer serverPlayer) {
               RECENT_ABBOT_BLOCK_WINDOW.put(serverPlayer.getUUID(), 2);
            }

            if (event.getDamageSource().getEntity() instanceof LivingEntity attacker && attacker != blocker) {
               double x = blocker.getX() - attacker.getX();
               double z = blocker.getZ() - attacker.getZ();
               if (x * x + z * z < 1.0E-4) {
                  x = -blocker.getLookAngle().x;
                  z = -blocker.getLookAngle().z;
               }

               attacker.knockback(2.4, x, z);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingKnockBack(LivingKnockBackEvent event) {
      LivingEntity living = event.getEntity();
      if (living != null && !living.level().isClientSide()) {
         if (isUsingAbbotShield(living)) {
            event.setStrength(0.0F);
            event.setRatioX(0.0);
            event.setRatioZ(0.0);
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         if (!player.level().isClientSide()) {
            if (player instanceof ServerPlayer serverPlayer) {
               UUID id = player.getUUID();
               boolean cooldownNow = player.getCooldowns().isOnCooldown((Item)ThedullingModItems.ABBOT_SHIELD.get());
               boolean cooldownPrev = PREV_ABBOT_COOLDOWN.getOrDefault(id, false);
               int recentBlockWindow = RECENT_ABBOT_BLOCK_WINDOW.getOrDefault(id, 0);
               if (recentBlockWindow > 0 && !cooldownPrev && cooldownNow && serverPlayer.level() instanceof ServerLevel serverLevel) {
                  RodOfEarthWaveManager.start(serverLevel, serverPlayer, serverPlayer.blockPosition());
               }

               if (recentBlockWindow > 1) {
                  RECENT_ABBOT_BLOCK_WINDOW.put(id, recentBlockWindow - 1);
               } else if (recentBlockWindow == 1) {
                  RECENT_ABBOT_BLOCK_WINDOW.remove(id);
               }

               if (!cooldownNow && !cooldownPrev && !RECENT_ABBOT_BLOCK_WINDOW.containsKey(id)) {
                  PREV_ABBOT_COOLDOWN.remove(id);
               } else {
                  PREV_ABBOT_COOLDOWN.put(id, cooldownNow);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerLogout(PlayerLoggedOutEvent event) {
      Player player = event.getEntity();
      if (player != null) {
         UUID id = player.getUUID();
         PREV_ABBOT_COOLDOWN.remove(id);
         RECENT_ABBOT_BLOCK_WINDOW.remove(id);
      }
   }
}
