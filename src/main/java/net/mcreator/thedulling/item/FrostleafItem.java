package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

public abstract class FrostleafItem extends ArmorItem {
   private static final UUID[] MANA_UUIDS = new UUID[]{
      UUID.fromString("f7f07b0b-6a1d-4752-b704-0a6e82a76d01"),
      UUID.fromString("14b1934d-b9f3-4ec1-b8c4-b8aa10f7c932"),
      UUID.fromString("1df3c5f2-29fa-4f6c-b1ee-e65b1c671c63"),
      UUID.fromString("346862ca-2e19-47b0-9fd4-8406b6fd5474")
   };
   private static final UUID[] WARMTH_UUIDS = new UUID[]{
      UUID.fromString("8d043ba2-590c-4495-8f5f-2d7a27b89111"),
      UUID.fromString("b3da0852-86da-4d1d-bdfe-63d0d93f2ab2"),
      UUID.fromString("146b3be2-d6f0-4d22-8b2a-9d0f3ece06a3"),
      UUID.fromString("ee20ed30-6ba4-4895-a0e7-5f389fc652e4")
   };
   private final Type frostleafType;

   public FrostleafItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 29;
         }

         public int getDefenseForType(Type type) {
            return new int[]{3, 6, 8, 3}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 14;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "item.armor.equip_diamond"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.VERGLASTEEL_INGOT.get())});
         }

         public String getName() {
            return "frostleaf";
         }

         public float getToughness() {
            return 2.0F;
         }

         public float getKnockbackResistance() {
            return 0.0F;
         }
      }, type, properties);
      this.frostleafType = type;
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getDefaultAttributeModifiers(slot));
      if (slot == this.frostleafType.getSlot()) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA.get(), new AttributeModifier(MANA_UUIDS[slot.getIndex()], "Frostleaf mana bonus", 3.0, Operation.ADDITION)
         );
         builder.put(
            (Attribute)ThedullingModAttributes.WARMTH.get(),
            new AttributeModifier(WARMTH_UUIDS[slot.getIndex()], "Frostleaf warmth bonus", 1.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }

   public static class Boots extends FrostleafItem {
      public Boots() {
         super(Type.BOOTS, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.frostleaf_boots.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/frostleafarmor_layer_1.png";
      }
   }

   public static class Chestplate extends FrostleafItem {
      public Chestplate() {
         super(Type.CHESTPLATE, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.frostleaf_chestplate.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/frostleafarmor_layer_1.png";
      }
   }

   public static class Helmet extends FrostleafItem {
      public Helmet() {
         super(Type.HELMET, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.frostleaf_helmet.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/frostleafarmor_layer_1.png";
      }
   }

   public static class Leggings extends FrostleafItem {
      public Leggings() {
         super(Type.LEGGINGS, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.frostleaf_leggings.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/frostleafarmor_layer_2.png";
      }
   }
}
