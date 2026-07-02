package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
public class AbyssalAffinityEvents {
   private static final int HASTE_TICKS = 200;
   private static final int HASTE_AMPLIFIER = 1;

   @SubscribeEvent
   public static void onLivingTick(LivingTickEvent event) {
      LivingEntity ent = event.getEntity();
      if (ent.level() instanceof ServerLevel level) {
         ItemStack helm = ent.getItemBySlot(EquipmentSlot.HEAD);
         if (!helm.isEmpty()) {
            int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.ABYSSAL_AFFINITY.get(), helm);
            if (lvl > 0) {
               BlockPos eyePos = BlockPos.containing(ent.getX(), ent.getEyeY(), ent.getZ());
               if (!level.getFluidState(eyePos).isEmpty()) {
                  MobEffectInstance cur = ent.getEffect(MobEffects.DIG_SPEED);
                  if (cur == null || cur.getAmplifier() < 1 || cur.getDuration() < 180) {
                     ent.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200, 1, true, true, true));
                  }
               }
            }
         }
      }
   }
}
