package net.mcreator.thedulling.enchantment;

import java.util.List;
import net.mcreator.thedulling.event.InfernoHandler;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public class InfernalAspectEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.create(
      "thedulling_infernal_aspect", item -> Enchantments.FIRE_ASPECT.canEnchant(new ItemStack(item))
   );

   public InfernalAspectEnchantment() {
      super(Rarity.VERY_RARE, ENCHANTMENT_CATEGORY, EquipmentSlot.values());
   }

   public int getMaxLevel() {
      return 1;
   }

   public int getMinCost(int level) {
      return 1 + level * 10;
   }

   public int getMaxCost(int level) {
      return 6 + level * 10;
   }

   protected boolean checkCompatibility(Enchantment enchantment) {
      return super.checkCompatibility(enchantment) && !List.of(Enchantments.FIRE_ASPECT).contains(enchantment);
   }

   public boolean isDiscoverable() {
      return false;
   }

   public boolean isTradeable() {
      return false;
   }

   @EventBusSubscriber(
      modid = "thedulling",
      bus = Bus.FORGE
   )
   public static class Events {
      @SubscribeEvent
      public static void onLivingHurt(LivingHurtEvent event) {
         if (event.getEntity() != null && event.getSource() != null) {
            if (!event.getEntity().level().isClientSide()) {
               if (event.getSource().getEntity() instanceof LivingEntity attacker) {
                  if (event.getSource().getDirectEntity() == attacker) {
                     ItemStack weapon = attacker.getMainHandItem();
                     if (!weapon.isEmpty()) {
                        int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.INFERNAL_ASPECT.get(), weapon);
                        if (lvl > 0) {
                           InfernoHandler.applyInferno(event.getEntity(), 80);
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
