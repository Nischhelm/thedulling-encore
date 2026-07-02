package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.ItemStack;

public class ShadowShellMobEffect extends MobEffect {
   public ShadowShellMobEffect() {
      super(MobEffectCategory.BENEFICIAL, -16777216);
   }

   public List<ItemStack> getCurativeItems() {
      return new ArrayList<>();
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return true;
   }
}
