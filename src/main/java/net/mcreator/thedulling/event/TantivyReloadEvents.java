package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class TantivyReloadEvents {
   private static final String MAIN_LOADING_KEY = "ThedullingTantivyMainLoading";
   private static final String OFF_LOADING_KEY = "ThedullingTantivyOffLoading";

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         if (!player.level().isClientSide()) {
            handleHand(player, InteractionHand.MAIN_HAND, "ThedullingTantivyMainLoading");
            handleHand(player, InteractionHand.OFF_HAND, "ThedullingTantivyOffLoading");
         }
      }
   }

   private static void handleHand(Player player, InteractionHand hand, String loadingKey) {
      ItemStack stack = player.getItemInHand(hand);
      CompoundTag data = player.getPersistentData();
      boolean hasTantivy = isTantivyCrossbow(stack);
      boolean chargedNow = hasTantivy && CrossbowItem.isCharged(stack);
      boolean loadingNow = hasTantivy && player.isUsingItem() && player.getUsedItemHand() == hand && !chargedNow;
      boolean wasLoading = data.getBoolean(loadingKey);
      if (wasLoading && chargedNow && player.getRandom().nextBoolean()) {
         player.heal(1.0F);
      }

      data.putBoolean(loadingKey, loadingNow);
   }

   private static boolean isTantivyCrossbow(ItemStack stack) {
      return !stack.isEmpty()
         && stack.getItem() instanceof CrossbowItem
         && EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.TANTIVY.get(), stack) > 0;
   }
}
