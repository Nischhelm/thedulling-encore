package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.mcreator.thedulling.world.RodOfEarthWaveManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
public class EverlastingEvents {
   @SubscribeEvent
   public static void onLivingDamage(LivingDamageEvent event) {
      if (event.getEntity() != null) {
         if (!event.getEntity().level().isClientSide()) {
            if (!(event.getAmount() <= 0.0F)) {
               if (event.getEntity() instanceof ServerPlayer sp) {
                  if (hasAnyEverlasting(sp)) {
                     if (sp.getRandom().nextFloat() < 0.05F) {
                        ServerLevel sl = (ServerLevel)sp.level();
                        RodOfEarthWaveManager.start(sl, sp, sp.blockPosition());
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean hasAnyEverlasting(ServerPlayer sp) {
      if (hasEverlasting(sp.getMainHandItem())) {
         return true;
      } else if (hasEverlasting(sp.getOffhandItem())) {
         return true;
      } else {
         for (ItemStack armor : sp.getArmorSlots()) {
            if (hasEverlasting(armor)) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean hasEverlasting(ItemStack stack) {
      return stack != null && !stack.isEmpty()
         ? EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.EVERLASTING.get(), stack) > 0
         : false;
   }
}
