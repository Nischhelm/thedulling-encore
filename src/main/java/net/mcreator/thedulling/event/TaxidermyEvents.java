package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.item.IlkItem;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class TaxidermyEvents {
   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      LivingEntity victim = event.getEntity();
      if (victim != null && !victim.level().isClientSide()) {
         if (!(victim instanceof Player)) {
            DamageSource source = event.getSource();
            Entity attackerEntity = source.getEntity();
            Entity directEntity = source.getDirectEntity();
            if (attackerEntity instanceof LivingEntity attacker) {
               if (directEntity == attacker) {
                  ItemStack weapon = attacker.getMainHandItem();
                  if (!weapon.isEmpty()) {
                     int level = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.TAXIDERMY.get(), weapon);
                     if (level > 0) {
                        if (!(attacker.getRandom().nextFloat() >= 0.5F)) {
                           ItemStack ilk = new ItemStack((ItemLike)ThedullingModItems.ILK.get());
                           IlkItem.setStoredEntity(ilk, victim);
                           victim.spawnAtLocation(ilk);
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
