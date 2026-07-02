package net.mcreator.thedulling.enchantment;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LootingLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

public class MidasTouchEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.create(
      "thedulling_midas_touch", item -> Enchantments.MOB_LOOTING.canEnchant(new ItemStack(item))
   );

   public MidasTouchEnchantment() {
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
      return super.checkCompatibility(enchantment) && !List.of(Enchantments.MOB_LOOTING).contains(enchantment);
   }

   public boolean isDiscoverable() {
      return false;
   }

   public boolean isTradeable() {
      return false;
   }

   @EventBusSubscriber
   public static class Events {
      @SubscribeEvent
      public static void onLootingLevel(LootingLevelEvent event) {
         if (event != null && event.getDamageSource() != null) {
            Entity attackerEnt = event.getDamageSource().getEntity();
            Entity directEnt = event.getDamageSource().getDirectEntity();
            if (attackerEnt instanceof LivingEntity attacker) {
               if (directEnt == attackerEnt) {
                  ItemStack weapon = attacker.getMainHandItem();
                  if (!weapon.isEmpty()) {
                     int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.MIDAS_TOUCH.get(), weapon);
                     if (lvl > 0) {
                        if (event.getLootingLevel() < 5) {
                           event.setLootingLevel(5);
                        }
                     }
                  }
               }
            }
         }
      }

      @SubscribeEvent
      public static void onLivingDeath(LivingDeathEvent event) {
         if (event.getEntity() != null && event.getSource() != null) {
            if (event.getSource().getDirectEntity() instanceof Player player) {
               ItemStack weapon = player.getMainHandItem();
               if (!weapon.isEmpty()) {
                  int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.MIDAS_TOUCH.get(), weapon);
                  if (lvl > 0) {
                     player.addEffect(new MobEffectInstance(MobEffects.LUCK, 600, 1, false, true, true));
                  }
               }
            }
         }
      }
   }
}
