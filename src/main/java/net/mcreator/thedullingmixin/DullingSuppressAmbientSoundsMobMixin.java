package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.InfectionStateData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.npc.AbstractVillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Mob.class})
public abstract class DullingSuppressAmbientSoundsMobMixin {
   @Inject(
      method = {"playAmbientSound"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$suppressAmbientWhenInfected(CallbackInfo ci) {
      Object ob = this;
      Mob self = (Mob)ob;
      if (self.level() instanceof ServerLevel sl) {
         if (InfectionStateData.isInfectionActive(sl)) {
            if (self instanceof Animal || self instanceof AmbientCreature || self instanceof AbstractVillager || self instanceof AbstractIllager) {
               ci.cancel();
            }
         }
      }
   }
}
