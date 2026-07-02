package net.mcreator.thedulling;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class MatriarchTravelFlags {
   private static final String FLAG_PREFIX = "thedulling_matriarch_flag_";
   private static final String VISITED_LOST_INTERFOLD_KEY = "thedulling_matriarch_flag_visited_lost_interfold";
   private static final String PLANTED_BURGEONING_SEED_KEY = "thedulling_matriarch_flag_planted_burgeoning_seed";
   private static final ResourceLocation LOST_INTERFOLD = ResourceLocation.fromNamespaceAndPath("thedulling", "lost_interfold");

   public static boolean hasVisitedLostInterfold(ServerPlayer player) {
      return player.getPersistentData().getBoolean("thedulling_matriarch_flag_visited_lost_interfold");
   }

   public static boolean hasPlantedBurgeoningSeed(ServerPlayer player) {
      return player.getPersistentData().getBoolean("thedulling_matriarch_flag_planted_burgeoning_seed");
   }

   public static void markPlantedBurgeoningSeed(ServerPlayer player) {
      player.getPersistentData().putBoolean("thedulling_matriarch_flag_planted_burgeoning_seed", true);
   }

   @SubscribeEvent
   public static void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer player && event.getTo().location().equals(LOST_INTERFOLD)) {
         player.getPersistentData().putBoolean("thedulling_matriarch_flag_visited_lost_interfold", true);
      }
   }
}
