package net.mcreator.thedullingmixin;

import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PrimedTnt.class})
public class MegaTntPrimedTntMixin {
   @Unique
   private static final String MEGA_TAG = "thedulling_mega_tnt";

   @Inject(
      method = {"explode()V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$mega_explode(CallbackInfo ci) {
      Object self = this;
      PrimedTnt tnt = (PrimedTnt) self;
      if ( tnt.getPersistentData().getBoolean("thedulling_mega_tnt")) {
         Level level = tnt.level();
         if (!level.isClientSide) {
            float radius = 20.0F;
            level.explode(tnt, tnt.getX(), tnt.getY(0.0625), tnt.getZ(), radius, ExplosionInteraction.TNT);
            tnt.discard();
         }

         ci.cancel();
      }
   }
}
