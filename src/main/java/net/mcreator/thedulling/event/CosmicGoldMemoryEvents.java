package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.world.CosmicGoldMemoryData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class CosmicGoldMemoryEvents {
   private CosmicGoldMemoryEvents() {
   }

   private static boolean isCosmicGoldWeapon(ItemStack stack) {
      return stack.isEmpty()
         ? false
         : stack.getItem() == ThedullingModItems.COSMIC_GOLD_SWORD.get() || stack.getItem() == ThedullingModItems.COSMIC_GOLD_AXE.get();
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         if (event.getSource().getEntity() instanceof ServerPlayer player) {
            if (event.getSource().getDirectEntity() == player) {
               ItemStack weapon = player.getMainHandItem();
               if (isCosmicGoldWeapon(weapon)) {
                  CosmicGoldMemoryData data = CosmicGoldMemoryData.get(player.serverLevel());
                  int bonus = data.getBonusAgainst(event.getEntity().getType());
                  if (bonus > 0) {
                     event.setAmount(event.getAmount() + (float)bonus);
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide) {
         LivingEntity killed = event.getEntity();
         if (event.getSource().getEntity() instanceof ServerPlayer player) {
            if (event.getSource().getDirectEntity() == player) {
               ItemStack weapon = player.getMainHandItem();
               if (isCosmicGoldWeapon(weapon)) {
                  CosmicGoldMemoryData data = CosmicGoldMemoryData.get(player.serverLevel());
                  int totalKills = data.addKill(killed.getType());
                  int nextThresholdTotal = data.getNextThresholdTotal(killed.getType());
                  showCenterProgress(player, killed, totalKills, nextThresholdTotal);
               }
            }
         }
      }
   }

   private static void showCenterProgress(ServerPlayer player, LivingEntity killed, int totalKills, int nextThresholdTotal) {
      Component message = Component.empty()
         .append(killed.getDisplayName().copy())
         .append(Component.literal(": " + totalKills + "/" + nextThresholdTotal))
         .withStyle(ChatFormatting.GRAY);
      player.displayClientMessage(message, true);
   }
}
