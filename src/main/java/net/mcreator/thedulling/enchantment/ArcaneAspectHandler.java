package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.EnchantedLivingHandler;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class ArcaneAspectHandler {
   private ArcaneAspectHandler() {
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      LivingEntity target = event.getEntity();
      if (target != null) {
         if (!target.level().isClientSide) {
            if (EnchantedLivingHandler.isEnchanted(target)) {
               Entity srcEntity = event.getSource().getEntity();
               Entity directEntity = event.getSource().getDirectEntity();
               if (srcEntity instanceof LivingEntity attacker) {
                  if (directEntity == attacker) {
                     ItemStack weapon = attacker.getMainHandItem();
                     int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.ARCANE_ASPECT.get(), weapon);
                     if (lvl <= 0) {
                        weapon = attacker.getOffhandItem();
                        lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.ARCANE_ASPECT.get(), weapon);
                     }

                     if (lvl > 0) {
                        EnchantedLivingHandler.setEnchanted(target, false);
                        target.level().playSound(null, target.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.0F, 1.5F);
                     }
                  }
               }
            }
         }
      }
   }
}
