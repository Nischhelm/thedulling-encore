package net.mcreator.thedulling;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ManaEvents {
   @SubscribeEvent
   public static void onPlayerClone(Clone event) {
      CompoundTag oldPersisted = event.getOriginal().getPersistentData().getCompound("PlayerPersisted");
      event.getEntity().getPersistentData().put("PlayerPersisted", oldPersisted.copy());
   }

   @SubscribeEvent
   public static void onPlayerLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer serverPlayer) {
         ManaPlayerData.reapplyPermanentManaModifier(serverPlayer);
         ManaPlayerData.getCurrentMana(serverPlayer);
         ManaPlayerData.sync(serverPlayer);
      }
   }

   @SubscribeEvent
   public static void onPlayerRespawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer serverPlayer) {
         ManaPlayerData.reapplyPermanentManaModifier(serverPlayer);
         ManaPlayerData.getCurrentMana(serverPlayer);
         ManaPlayerData.sync(serverPlayer);
      }
   }

   @SubscribeEvent
   public static void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer serverPlayer) {
         ManaPlayerData.reapplyPermanentManaModifier(serverPlayer);
         ManaPlayerData.getCurrentMana(serverPlayer);
         ManaPlayerData.sync(serverPlayer);
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END && !event.player.level().isClientSide()) {
         if (event.player instanceof ServerPlayer serverPlayer) {
            int var4 = ManaPlayerData.getMaxMana(serverPlayer);
            int current = ManaPlayerData.getCurrentMana(serverPlayer);
            if (current > var4) {
               ManaPlayerData.setCurrentMana(serverPlayer, var4);
            }

            if (serverPlayer.tickCount % 10 == 0) {
               ManaPlayerData.sync(serverPlayer);
            }
         }
      }
   }
}
