package net.mcreator.thedulling;

import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class RazorSharpnessAttributeHandler {
   private static final UUID RAZOR_ATTACK_SPEED_UUID = UUID.fromString("2c9c2f40-0f21-4b07-8b71-0f0eaa9d8f1a");

   @SubscribeEvent
   public static void onItemAttributeModifiers(ItemAttributeModifierEvent event) {
      if (event.getSlotType() == EquipmentSlot.MAINHAND) {
         ItemStack stack = event.getItemStack();
         int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.RAZOR_SHARPNESS.get(), stack);
         if (lvl > 0) {
            event.addModifier(
               Attributes.ATTACK_SPEED,
               new AttributeModifier(RAZOR_ATTACK_SPEED_UUID, "thedulling:razor_sharpness_speed", 0.2 * (double)lvl, Operation.ADDITION)
            );
         }
      }
   }
}
