package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.enchantment.ArcaneInfinityHooks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({BowItem.class})
public class BowItemMixin {
   @Redirect(
      method = {"releaseUsing"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"
      )
   )
   private void thedulling$arcaneInfinitySpecialArrowSave(ItemStack ammoStack, int amount, ItemStack bowStack, Level level, LivingEntity shooter, int timeLeft) {
      if (!ArcaneInfinityHooks.shouldPreserveAmmo(bowStack, ammoStack, shooter)) {
         ammoStack.shrink(amount);
      }
   }
}
