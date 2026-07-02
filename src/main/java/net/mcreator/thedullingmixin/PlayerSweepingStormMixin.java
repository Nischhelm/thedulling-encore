package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.event.SweepingStormRadialEvents;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Player.class})
public abstract class PlayerSweepingStormMixin {
   @ModifyArg(
      method = {"attack(Lnet/minecraft/world/entity/Entity;)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"
      ),
      slice = @Slice(
         from = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;sweepAttack()V"
         )
      ),
      require = 0
   )
   private float thedulling$sweepingStorm_fullSweepDamage(float originalSweepDamage) {
      Player self = (Player)(Object)this;
      ItemStack weapon = self.getMainHandItem();
      return EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.SWEEPING_STORM.get(), weapon) <= 0
         ? originalSweepDamage
         : (float)self.getAttributeValue(Attributes.ATTACK_DAMAGE);
   }

   @Inject(
      method = {"attack(Lnet/minecraft/world/entity/Entity;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/player/Player;sweepAttack()V",
         shift = Shift.AFTER
      )}
   )
   private void thedulling$sweepingStorm_radialSweep(Entity attackedEntity, CallbackInfo ci) {
      Player self = (Player)(Object)this;
      if (!self.level().isClientSide()) {
         ItemStack weapon = self.getMainHandItem();
         if (EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.SWEEPING_STORM.get(), weapon) > 0) {
            float base = (float)self.getAttributeValue(Attributes.ATTACK_DAMAGE);
            float bonus = 0.0F;
            if (attackedEntity instanceof LivingEntity living) {
               bonus = EnchantmentHelper.getDamageBonus(weapon, living.getMobType());
            }

            float originalAttackDamage = Math.max(0.0F, base + bonus);
            SweepingStormRadialEvents.queueRadialHits((ServerLevel)self.level(), self, originalAttackDamage);
         }
      }
   }
}
