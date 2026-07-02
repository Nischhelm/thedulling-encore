package net.mcreator.thedulling.event;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ElytraBanHandler {
   private static final ResourceKey<Level> HEART_DIM = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("thedulling", "heart_of_the_dulling"));

   @SubscribeEvent
   public static void onEquipChange(LivingEquipmentChangeEvent event) {
      if (event.getEntity() instanceof Player player) {
         if (event.getSlot() == EquipmentSlot.CHEST) {
            if (isHeart(player.level())) {
               ItemStack newItem = event.getTo();
               if (newItem.getItem() instanceof ElytraItem && player instanceof ServerPlayer sp) {
                  sp.getServer().execute(() -> ejectElytra(sp));
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         if (!player.level().isClientSide) {
            if (isHeart(player.level())) {
               ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
               if (chest.getItem() instanceof ElytraItem) {
                  ejectElytra((ServerPlayer)player);
               }
            }
         }
      }
   }

   private static boolean isHeart(Level level) {
      return level != null && level.dimension() == HEART_DIM;
   }

   private static void ejectElytra(ServerPlayer player) {
      ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
      if (chest.getItem() instanceof ElytraItem) {
         player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
         ItemStack copy = chest.copy();
         boolean added = player.getInventory().add(copy);
         if (!added) {
            player.drop(copy, false);
         }

         player.displayClientMessage(
            Component.literal("A crushing stillness rejects the Elytra. Only The Dulling is allowed to fly in this world.")
               .withStyle(new ChatFormatting[]{ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC}),
            true
         );
      }
   }
}
