package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ArmorCrushMobEffect extends MobEffect {
   private static final UUID ARMOR_UUID = UUID.fromString("d7c2f0b1-7b7b-4f2a-bd0e-1b5b4a7d2c11");
   private static final UUID TOUGHNESS_UUID = UUID.fromString("3f0b6a4d-2c23-41d7-8e2b-4ce7d9f9a2c3");

   public ArmorCrushMobEffect() {
      super(MobEffectCategory.HARMFUL, 41120);
      this.addAttributeModifier(Attributes.ARMOR, ARMOR_UUID.toString(), -0.5, Operation.MULTIPLY_TOTAL);
      this.addAttributeModifier(Attributes.ARMOR_TOUGHNESS, TOUGHNESS_UUID.toString(), -0.5, Operation.MULTIPLY_TOTAL);
   }

   public List<ItemStack> getCurativeItems() {
      ArrayList<ItemStack> cures = new ArrayList<>();
      cures.add(new ItemStack(Items.TOTEM_OF_UNDYING));
      return cures;
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return false;
   }
}
