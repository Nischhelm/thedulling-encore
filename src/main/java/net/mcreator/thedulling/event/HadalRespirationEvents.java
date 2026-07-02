package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class HadalRespirationEvents {
   @SubscribeEvent
   public static void onLivingTick(LivingTickEvent event) {
      LivingEntity ent = event.getEntity();
      if (!ent.level().isClientSide()) {
         ItemStack helm = ent.getItemBySlot(EquipmentSlot.HEAD);
         if (!helm.isEmpty()) {
            int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.HADAL_RESPIRATION.get(), helm);
            if (lvl > 0) {
               if (ent.isUnderWater() || ent.isInWaterOrBubble()) {
                  int max = ent.getMaxAirSupply();
                  if (ent.getAirSupply() < max) {
                     ent.setAirSupply(max);
                  }
               }
            }
         }
      }
   }
}
