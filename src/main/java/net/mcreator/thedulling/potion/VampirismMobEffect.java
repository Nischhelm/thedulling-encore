package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.ItemStack;

public class VampirismMobEffect extends MobEffect {
   public VampirismMobEffect() {
      super(MobEffectCategory.BENEFICIAL, -8649467);
   }

   public List<ItemStack> getCurativeItems() {
      return new ArrayList<>();
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return true;
   }
}
