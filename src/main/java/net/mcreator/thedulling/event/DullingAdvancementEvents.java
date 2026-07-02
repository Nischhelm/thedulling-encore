package net.mcreator.thedulling.event;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DullingAdvancementEvents {
   private static final ResourceLocation ROOT_ADV = ResourceLocation.fromNamespaceAndPath("thedulling", "root");
   private static final ResourceLocation ARMAGEDDON_ADV = ResourceLocation.fromNamespaceAndPath("thedulling", "armageddon");
   private static final String CRIT = "unlocked";

   @SubscribeEvent
   public static void onPlayerLoggedIn(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         award(player, ROOT_ADV, "unlocked");
      }
   }

   @SubscribeEvent
   public static void onBlockBreak(BreakEvent event) {
      if (event.getPlayer() instanceof ServerPlayer player) {
         BlockState var4 = event.getState();
         ResourceLocation key = ForgeRegistries.BLOCKS.getKey(var4.getBlock());
         if (key != null) {
            if ("thedulling".equals(key.getNamespace()) && "sacreligious_core".equals(key.getPath())) {
               award(player, ARMAGEDDON_ADV, "unlocked");
            }
         }
      }
   }

   public static void award(ServerPlayer player, ResourceLocation advId, String criterion) {
      Advancement adv = player.server.getAdvancements().getAdvancement(advId);
      if (adv != null) {
         AdvancementProgress prog = player.getAdvancements().getOrStartProgress(adv);
         if (!prog.isDone()) {
            player.getAdvancements().award(adv, criterion);
         }
      }
   }
}
