package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.ThedullingDamageTypes;
import net.mcreator.thedulling.entity.ThoriumArrowProjectileEntity;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({AbstractArrow.class})
public abstract class ThoriumArrowDamageTypeMixin {
   @ModifyArg(
      method = {"onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"
      ),
      index = 0
   )
   private DamageSource thedulling$thoriumArrowUsesRadiation(DamageSource original) {
      Object ob = this;
      AbstractArrow self = (AbstractArrow)ob;
      if (!(self instanceof ThoriumArrowProjectileEntity)) {
         return original;
      } else {
         Entity attacker = self.getOwner();
         Reference<DamageType> holder = self.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ThedullingDamageTypes.RADIATION);
         return new DamageSource(holder, self, attacker);
      }
   }
}
