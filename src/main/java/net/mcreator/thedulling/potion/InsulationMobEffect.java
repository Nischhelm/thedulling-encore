package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class InsulationMobEffect extends MobEffect {
   public InsulationMobEffect() {
      super(MobEffectCategory.BENEFICIAL, -4304107);
      this.addAttributeModifier((Attribute)ThedullingModAttributes.WARMTH.get(), "fb00dcfa-b871-3196-b114-032141090aca", 2.0, Operation.ADDITION);
   }

   public List<ItemStack> getCurativeItems() {
      ArrayList<ItemStack> cures = new ArrayList<>();
      cures.add(new ItemStack(Items.MILK_BUCKET));
      return cures;
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return true;
   }
}
