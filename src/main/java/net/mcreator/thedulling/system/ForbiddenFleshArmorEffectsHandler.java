package net.mcreator.thedulling.system;

import java.util.UUID;
import net.mcreator.thedulling.item.ForbiddenFleshArmorItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class ForbiddenFleshArmorEffectsHandler {
   private static final UUID FULL_SET_SPEED_UUID = UUID.fromString("ad978318-6d52-41ef-80bb-51c18e56c5b1");

   private ForbiddenFleshArmorEffectsHandler() {
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         if (!player.level().isClientSide) {
            applyFullSetMovementSpeed(player);
         }
      }
   }

   @SubscribeEvent
   public static void onBreakSpeed(BreakSpeed event) {
      Player player = event.getEntity();
      if (player != null) {
         if (hasFullSet(player)) {
            event.setNewSpeed(event.getNewSpeed() * 1.5F);
         }
      }
   }

   private static void applyFullSetMovementSpeed(Player player) {
      AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
      if (speed != null) {
         speed.removeModifier(FULL_SET_SPEED_UUID);
         if (hasFullSet(player)) {
            speed.addTransientModifier(new AttributeModifier(FULL_SET_SPEED_UUID, "Forbidden flesh full set movement speed", 0.5, Operation.MULTIPLY_TOTAL));
         }
      }
   }

   private static boolean hasFullSet(Player player) {
      ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
      ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
      ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
      ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
      return head.getItem() instanceof ForbiddenFleshArmorItem.Helmet
         && chest.getItem() instanceof ForbiddenFleshArmorItem.Chestplate
         && legs.getItem() instanceof ForbiddenFleshArmorItem.Leggings
         && feet.getItem() instanceof ForbiddenFleshArmorItem.Boots;
   }
}
