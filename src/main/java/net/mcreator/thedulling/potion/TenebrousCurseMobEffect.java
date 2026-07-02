package net.mcreator.thedulling.potion;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class TenebrousCurseMobEffect extends MobEffect {
   public TenebrousCurseMobEffect() {
      super(MobEffectCategory.HARMFUL, -15794176);
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return true;
   }
}
