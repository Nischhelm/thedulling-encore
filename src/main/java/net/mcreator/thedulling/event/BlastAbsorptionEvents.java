package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class BlastAbsorptionEvents {
   private static final float BASE_HEAL = 5.0F;
   private static final float HEAL_PER_PIECE = 1.0F;
   private static final int BASE_RESIST_SECONDS = 10;
   private static final int RESIST_SECONDS_PER_PIECE = 2;
   private static final int RESIST_AMPLIFIER = 1;
   private static final float EXTRA_BLAST_MULTIPLIER_PER_PIECE = 0.2F;
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      LivingEntity victim = event.getEntity();
      if (event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
         int pieces = countBlastAbsorptionPieces(victim);
         if (pieces > 0) {
            if (!(event.getAmount() <= 0.0F)) {
               float heal = 5.0F + 1.0F * (float)pieces;
               victim.heal(heal);
               int seconds = 10 + 2 * pieces;
               int ticks = seconds * 20;
               MobEffectInstance cur = victim.getEffect(MobEffects.DAMAGE_RESISTANCE);
               if (cur == null || cur.getAmplifier() < 1 || cur.getDuration() < ticks) {
                  victim.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 1, true, true, true));
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingDamage(LivingDamageEvent event) {
      LivingEntity victim = event.getEntity();
      if (event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
         int pieces = countBlastAbsorptionPieces(victim);
         if (pieces > 0) {
            float amount = event.getAmount();
            if (!(amount <= 0.0F)) {
               float multiplier = 1.0F;

               for (int i = 0; i < pieces; i++) {
                  multiplier *= 0.2F;
               }

               event.setAmount(amount * multiplier);
            }
         }
      }
   }

   private static int countBlastAbsorptionPieces(LivingEntity ent) {
      int pieces = 0;

      for (EquipmentSlot slot : ARMOR_SLOTS) {
         ItemStack stack = ent.getItemBySlot(slot);
         if (!stack.isEmpty()) {
            int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.BLAST_ABSORPTION.get(), stack);
            if (lvl > 0) {
               pieces++;
            }
         }
      }

      return pieces;
   }
}
