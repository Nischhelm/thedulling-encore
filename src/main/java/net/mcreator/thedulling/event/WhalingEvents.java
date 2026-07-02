package net.mcreator.thedulling.event;

import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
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
public class WhalingEvents {
   private static final UUID WHALING_DAMAGE_UUID = UUID.fromString("7c8e4f4c-7cb8-4db5-bb69-3e3d5c0ebd91");
   private static final UUID WHALING_SPEED_UUID = UUID.fromString("b79ed9ad-bf8e-4c88-a1b5-d3afbc1ffcb2");
   private static final AttributeModifier WHALING_DAMAGE_MODIFIER = new AttributeModifier(
      WHALING_DAMAGE_UUID, "Whaling trident damage bonus", 3.0, Operation.ADDITION
   );
   private static final AttributeModifier WHALING_SPEED_MODIFIER = new AttributeModifier(
      WHALING_SPEED_UUID, "Whaling trident speed bonus", 0.4, Operation.ADDITION
   );

   @SubscribeEvent
   public static void onItemAttributes(ItemAttributeModifierEvent event) {
      if (event.getSlotType() == EquipmentSlot.MAINHAND) {
         ItemStack stack = event.getItemStack();
         if (!stack.isEmpty()) {
            if (stack.getItem() instanceof TridentItem) {
               int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.WHALING.get(), stack);
               if (lvl > 0) {
                  event.addModifier(Attributes.ATTACK_DAMAGE, WHALING_DAMAGE_MODIFIER);
                  event.addModifier(Attributes.ATTACK_SPEED, WHALING_SPEED_MODIFIER);
               }
            }
         }
      }
   }
}
