package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.ThedullingMod;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Entity.class})
public abstract class EntityPigDiscardTraceMixin {
   @Inject(
      method = {"discard"},
      at = {@At("HEAD")}
   )
   private void thedulling$tracePigDiscard(CallbackInfo ci) {
      Object ob = this;
      Entity self = (Entity)ob;
      if (!self.level().isClientSide()) {
         if (self.getType() == EntityType.PIG) {
            ThedullingMod.LOGGER
               .error(
                  "[PigTrace] discard() called for pig uuid={} pos={} tickCount={}",
                  self.getUUID(),
                  self.position(),
                  self.tickCount,
                  new RuntimeException("Pig discard trace")
               );
         }
      }
   }

   @Inject(
      method = {"remove"},
      at = {@At("HEAD")}
   )
   private void thedulling$tracePigRemove(RemovalReason reason, CallbackInfo ci) {
      Object ob = this;
      Entity self = (Entity)ob;
      if (!self.level().isClientSide()) {
         if (self.getType() == EntityType.PIG) {
            if (reason == RemovalReason.DISCARDED) {
               ThedullingMod.LOGGER
                  .error(
                     "[PigTrace] remove({}) called for pig uuid={} pos={} tickCount={}",
                     reason,
                     self.getUUID(),
                     self.position(),
                     self.tickCount,
                     new RuntimeException("Pig remove trace")
                  );
            }
         }
      }
   }
}
