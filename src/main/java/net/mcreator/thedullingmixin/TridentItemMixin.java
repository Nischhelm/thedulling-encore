package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.enchantment.MaelstromHooks;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({TridentItem.class})
public class TridentItemMixin {
   @Inject(
      method = {"use"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$allowDryMaelstromUse(
      Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir
   ) {
      ItemStack stack = player.getItemInHand(hand);
      if (stack.getDamageValue() < stack.getMaxDamage() - 1) {
         int riptide = EnchantmentHelper.getRiptide(stack);
         if (riptide > 0) {
            if (!player.isInWaterOrRain()) {
               if (MaelstromHooks.canUseDryDashNow(stack, level)) {
                  player.startUsingItem(hand);
                  cir.setReturnValue(InteractionResultHolder.consume(stack));
               }
            }
         }
      }
   }

   @Inject(
      method = {"releaseUsing"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$dryMaelstromRelease(ItemStack stack, Level level, LivingEntity living, int timeLeft, CallbackInfo ci) {
      if (living instanceof Player player) {
         if (!player.isInWaterOrRain()) {
            int riptide = EnchantmentHelper.getRiptide(stack);
            if (riptide > 0) {
               if (MaelstromHooks.canUseDryDashNow(stack, level)) {
                  Object self = this;
                  int usedTicks = ((TridentItem)self).getUseDuration(stack) - timeLeft;
                  if (usedTicks >= 10) {
                     if (!level.isClientSide) {
                        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(living.getUsedItemHand()));
                     }

                     player.awardStat(Stats.ITEM_USED.get((TridentItem)self));
                     float yaw = player.getYRot();
                     float pitch = player.getXRot();
                     float x = -Mth.sin(yaw * (float) (Math.PI / 180.0)) * Mth.cos(pitch * (float) (Math.PI / 180.0));
                     float y = -Mth.sin(pitch * (float) (Math.PI / 180.0));
                     float z = Mth.cos(yaw * (float) (Math.PI / 180.0)) * Mth.cos(pitch * (float) (Math.PI / 180.0));
                     float len = Mth.sqrt(x * x + y * y + z * z);
                     float speed = 3.0F * ((1.0F + (float)riptide) / 4.0F);
                     x *= speed / len;
                     y *= speed / len;
                     z *= speed / len;
                     player.push((double)x, (double)y, (double)z);
                     player.startAutoSpinAttack(20);
                     if (player.onGround()) {
                        player.move(MoverType.SELF, new Vec3(0.0, 1.1999999F, 0.0));
                     }

                     SoundEvent sound;
                     if (riptide >= 3) {
                        sound = SoundEvents.TRIDENT_RIPTIDE_3;
                     } else if (riptide == 2) {
                        sound = SoundEvents.TRIDENT_RIPTIDE_2;
                     } else {
                        sound = SoundEvents.TRIDENT_RIPTIDE_1;
                     }

                     level.playSound(null, player, sound, SoundSource.PLAYERS, 1.0F, 1.0F);
                     MaelstromHooks.consumeDryDash(stack, level);
                     ci.cancel();
                  }
               }
            }
         }
      }
   }
}
