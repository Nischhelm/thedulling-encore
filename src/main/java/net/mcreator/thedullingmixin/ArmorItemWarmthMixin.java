package net.mcreator.thedullingmixin;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ArmorItem.class})
public abstract class ArmorItemWarmthMixin {
   @Shadow
   public abstract ArmorMaterial getMaterial();

   private static UUID warmthUuidForSlot(EquipmentSlot slot) {
      return switch (slot) {
         case HEAD -> UUID.fromString("a1f8b2c4-1d2e-4f10-8a1b-111111111111");
         case CHEST -> UUID.fromString("a1f8b2c4-1d2e-4f10-8a1b-222222222222");
         case LEGS -> UUID.fromString("a1f8b2c4-1d2e-4f10-8a1b-333333333333");
         case FEET -> UUID.fromString("a1f8b2c4-1d2e-4f10-8a1b-444444444444");
         default -> UUID.fromString("a1f8b2c4-1d2e-4f10-8a1b-555555555555");
      };
   }

   @Inject(
      method = {"getDefaultAttributeModifiers"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void thedulling$addWarmth(EquipmentSlot slot, CallbackInfoReturnable<Multimap<Attribute, AttributeModifier>> cir) {
      Multimap<Attribute, AttributeModifier> original = (Multimap<Attribute, AttributeModifier>)cir.getReturnValue();
      if (original != null && !original.isEmpty()) {
         ArmorMaterial mat = this.getMaterial();
         double bonus = 0.0;
         if (mat == ArmorMaterials.LEATHER) {
            bonus = 0.5;
         } else if (mat == ArmorMaterials.NETHERITE) {
            bonus = 0.25;
         }

         if (!(bonus <= 0.0)) {
            Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
            b.putAll(original);
            b.put(
               (Attribute)ThedullingModAttributes.WARMTH.get(),
               new AttributeModifier(warmthUuidForSlot(slot), "thedulling:warmth_from_armor", bonus, Operation.ADDITION)
            );
            cir.setReturnValue(b.build());
         }
      }
   }
}
