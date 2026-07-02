package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.mcreator.thedulling.world.RodOfEarthWaveManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DemonicReflectionEvents {
   @SubscribeEvent
   public static void onLivingDamage(LivingDamageEvent event) {
      if (event.getEntity() != null) {
         if (!event.getEntity().level().isClientSide()) {
            LivingEntity wearer = event.getEntity();
            float dmg = event.getAmount();
            if (!(dmg <= 0.0F)) {
               DamageSource src = event.getSource();
               if (src != null) {
                  if (src.getEntity() instanceof LivingEntity attacker) {
                     int pieces = countPieces(wearer);
                     if (pieces > 0) {
                        double minPct = Math.min(0.2, (double)pieces * 0.05);
                        double maxPct = Math.min(0.25, (double)pieces * 0.0625);
                        double pct = minPct + wearer.getRandom().nextDouble() * (maxPct - minPct);
                        float reflect = (float)((double)dmg * pct);
                        if (reflect > 0.0F) {
                           attacker.hurt(wearer.damageSources().thorns(wearer), reflect);
                        }

                        if (dmg > 10.0F && wearer instanceof ServerPlayer sp) {
                           ServerLevel sl = (ServerLevel)sp.level();
                           RodOfEarthWaveManager.start(sl, sp, sp.blockPosition());
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static int countPieces(LivingEntity wearer) {
      int count = 0;

      for (ItemStack armor : wearer.getArmorSlots()) {
         if (!armor.isEmpty()) {
            int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.DEMONIC_REFLECTION.get(), armor);
            if (lvl > 0) {
               count++;
            }
         }
      }

      return count;
   }
}
