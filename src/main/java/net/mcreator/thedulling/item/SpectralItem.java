package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

public abstract class SpectralItem extends ArmorItem {
   private static final UUID HELMET_WARMTH_UUID = UUID.fromString("bb1c33c2-0c6c-4f7b-8e88-7b3e8fdc1001");
   private static final UUID CHESTPLATE_WARMTH_UUID = UUID.fromString("bb1c33c2-0c6c-4f7b-8e88-7b3e8fdc1002");
   private static final UUID LEGGINGS_WARMTH_UUID = UUID.fromString("bb1c33c2-0c6c-4f7b-8e88-7b3e8fdc1003");
   private static final UUID BOOTS_WARMTH_UUID = UUID.fromString("bb1c33c2-0c6c-4f7b-8e88-7b3e8fdc1004");
   private final Type armorType;

   public SpectralItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 25;
         }

         public int getDefenseForType(Type type) {
            return new int[]{2, 5, 6, 2}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 20;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "item.armor.equip_leather"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.CONDEMNED_SOUL.get())});
         }

         public String getName() {
            return "spectral";
         }

         public float getToughness() {
            return 0.0F;
         }

         public float getKnockbackResistance() {
            return 0.0F;
         }
      }, type, properties);
      this.armorType = type;
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Multimap<Attribute, AttributeModifier> original = super.getDefaultAttributeModifiers(slot);
      if (slot != this.armorType.getSlot()) {
         return original;
      } else {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(original);
         builder.put(
            (Attribute)ThedullingModAttributes.WARMTH.get(),
            new AttributeModifier(getWarmthModifierUuid(this.armorType), "Spectral armor warmth", 5.0, Operation.ADDITION)
         );
         return builder.build();
      }
   }

   private static UUID getWarmthModifierUuid(Type type) {
      return switch (type) {
         case HELMET -> HELMET_WARMTH_UUID;
         case CHESTPLATE -> CHESTPLATE_WARMTH_UUID;
         case LEGGINGS -> LEGGINGS_WARMTH_UUID;
         case BOOTS -> BOOTS_WARMTH_UUID;
         default -> throw new IncompatibleClassChangeError();
      };
   }

   public static class Boots extends SpectralItem {
      public Boots() {
         super(Type.BOOTS, new Properties());
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/spectral_layer_1.png";
      }
   }

   public static class Chestplate extends SpectralItem {
      public Chestplate() {
         super(Type.CHESTPLATE, new Properties());
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/spectral_layer_1.png";
      }
   }

   public static class Helmet extends SpectralItem {
      public Helmet() {
         super(Type.HELMET, new Properties());
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/spectral_layer_1.png";
      }
   }

   public static class Leggings extends SpectralItem {
      public Leggings() {
         super(Type.LEGGINGS, new Properties());
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/spectral_layer_2.png";
      }
   }
}
