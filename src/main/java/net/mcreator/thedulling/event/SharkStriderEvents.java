package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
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
public class SharkStriderEvents {
   private static final int DOLPHIN_TICKS = 200;
   private static final int DOLPHIN_AMPLIFIER = 1;

   @SubscribeEvent
   public static void onLivingTick(LivingTickEvent event) {
      LivingEntity ent = event.getEntity();
      if (ent.level() instanceof ServerLevel level) {
         ItemStack boots = ent.getItemBySlot(EquipmentSlot.FEET);
         if (!boots.isEmpty()) {
            int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.SHARK_STRIDER.get(), boots);
            if (lvl > 0) {
               BlockPos eyePos = BlockPos.containing(ent.getX(), ent.getEyeY(), ent.getZ());
               if (level.getFluidState(eyePos).is(FluidTags.WATER)) {
                  MobEffectInstance cur = ent.getEffect(MobEffects.DOLPHINS_GRACE);
                  if (cur == null || cur.getAmplifier() < 1 || cur.getDuration() < 180) {
                     ent.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 200, 1, true, true, true));
                  }
               }
            }
         }
      }
   }
}
