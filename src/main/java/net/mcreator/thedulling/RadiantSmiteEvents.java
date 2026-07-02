package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class RadiantSmiteEvents {
   private static final float UNDEAD_DAMAGE_MULT = 4.0F;

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         if (event.getEntity().getMobType() == MobType.UNDEAD) {
            if (event.getSource().getDirectEntity() instanceof LivingEntity attacker) {
               ItemStack var4 = attacker.getMainHandItem();
               int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.RADIANT_SMITE.get(), var4);
               if (lvl > 0) {
                  event.setAmount(event.getAmount() * 4.0F);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         if (event.getEntity().getMobType() == MobType.UNDEAD) {
            if (event.getSource().getEntity() instanceof LivingEntity attacker) {
               ItemStack var4 = attacker.getMainHandItem();
               int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.RADIANT_SMITE.get(), var4);
               if (lvl > 0) {
                  attacker.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 2, false, true, true));
                  attacker.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 1, false, true, true));
               }
            }
         }
      }
   }
}
