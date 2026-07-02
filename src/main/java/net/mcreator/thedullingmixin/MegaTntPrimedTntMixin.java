package net.mcreator.thedullingmixin;

import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PrimedTnt.class})
public class MegaTntPrimedTntMixin {
   private static final String MEGA_TAG = "thedulling_mega_tnt";

   @Inject(
      method = {"explode()V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$mega_explode(CallbackInfo ci) {
      PrimedTnt self = (PrimedTnt)this;
      if (self.getPersistentData().getBoolean("thedulling_mega_tnt")) {
         Level level = self.level();
         if (!level.isClientSide) {
            float radius = 20.0F;
            level.explode(self, self.getX(), self.getY(0.0625), self.getZ(), radius, ExplosionInteraction.TNT);
            self.discard();
         }

         ci.cancel();
      }
   }
}
