package net.mcreator.thedullingmixin;

import java.util.Map.Entry;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ExperienceOrb.class})
public class ConvalescenceEfficiencyMixin {
   private static final float CONVALESCENCE_MULT = 2.0F;

   @Inject(
      method = {"repairPlayerItems(Lnet/minecraft/world/entity/player/Player;I)I"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$convalescenceRepair(Player player, int amount, CallbackInfoReturnable<Integer> cir) {
      int remaining = amount;

      while (remaining > 0) {
         Entry<EquipmentSlot, ItemStack> entry = EnchantmentHelper.getRandomItemWith(Enchantments.MENDING, player, ItemStack::isDamaged);
         if (entry == null) {
            break;
         }

         ItemStack stack = entry.getValue();
         int dmg = stack.getDamageValue();
         if (dmg > 0) {
            float ratio = stack.getXpRepairRatio();
            if (EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.CONVALESCENCE.get(), stack) > 0) {
               ratio *= 2.0F;
            }

            int xpNeeded = (int)Math.ceil((double)dmg / (double)ratio);
            int xpUsed = Math.min(remaining, xpNeeded);
            int repair = (int)((float)xpUsed * ratio);
            if (repair > dmg) {
               repair = dmg;
            }

            stack.setDamageValue(dmg - repair);
            remaining -= xpUsed;
         }
      }

      cir.setReturnValue(remaining);
   }
}
