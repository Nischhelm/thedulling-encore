package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.mcreator.thedulling.world.RodOfEarthWaveManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
public class ScourgeOfArachneEvents {
   private static final float ARTHROPOD_DAMAGE_MULT = 4.0F;

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         if (event.getEntity().getMobType() == MobType.ARTHROPOD) {
            if (event.getSource().getDirectEntity() instanceof LivingEntity attacker) {
               ItemStack var4 = attacker.getMainHandItem();
               int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.SCOURGE_OF_ARACHNE.get(), var4);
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
         if (event.getEntity().getMobType() == MobType.ARTHROPOD) {
            if (event.getSource().getEntity() instanceof LivingEntity attacker) {
               ItemStack var7 = attacker.getMainHandItem();
               int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.SCOURGE_OF_ARACHNE.get(), var7);
               if (lvl > 0) {
                  if (attacker instanceof ServerPlayer sp && sp.level() instanceof ServerLevel sl) {
                     RodOfEarthWaveManager.start(sl, sp, sp.blockPosition());
                  }
               }
            }
         }
      }
   }
}
