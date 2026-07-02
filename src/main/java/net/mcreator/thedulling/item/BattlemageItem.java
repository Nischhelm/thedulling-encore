package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

public abstract class BattlemageItem extends ArmorItem {
   private static final UUID[] MANA_BONUS_UUIDS = new UUID[]{
      UUID.fromString("1c6fa1a2-4cf8-4bdf-9cf4-9f0c65db14a1"),
      UUID.fromString("4ec46640-0e5e-4bf2-bc31-fb6fc8ec8f92"),
      UUID.fromString("85ce0db8-0e77-49de-b46a-9227858f3f9d"),
      UUID.fromString("6c02ef8d-6972-4af7-87f9-3feff8f4db79")
   };
   private final Type battlemageType;

   public BattlemageItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 37;
         }

         public int getDefenseForType(Type type) {
            return new int[]{3, 5, 6, 3}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 15;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft","item.armor.equip_netherite"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack(Items.NETHERITE_INGOT)});
         }

         public String getName() {
            return "battlemage";
         }

         public float getToughness() {
            return 1.0F;
         }

         public float getKnockbackResistance() {
            return 0.1F;
         }
      }, type, properties);
      this.battlemageType = type;
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      if (slot == this.battlemageType.getSlot()) {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(super.getDefaultAttributeModifiers(slot));
         builder.put(
            (Attribute)ThedullingModAttributes.MANA.get(),
            new AttributeModifier(MANA_BONUS_UUIDS[this.battlemageType.getSlot().getIndex()], "Battlemage max mana bonus", 3.0, Operation.ADDITION)
         );
         return builder.build();
      } else {
         return super.getDefaultAttributeModifiers(slot);
      }
   }

   public static class Boots extends BattlemageItem {
      public Boots() {
         super(Type.BOOTS, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.battlemage_boots.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/battlemage_layer_1.png";
      }
   }

   public static class Chestplate extends BattlemageItem {
      public Chestplate() {
         super(Type.CHESTPLATE, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.battlemage_chestplate.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/battlemage_layer_1.png";
      }
   }

   public static class Helmet extends BattlemageItem {
      public Helmet() {
         super(Type.HELMET, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.battlemage_helmet.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/battlemage_layer_1.png";
      }
   }

   public static class Leggings extends BattlemageItem {
      public Leggings() {
         super(Type.LEGGINGS, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.battlemage_leggings.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/battlemage_layer_2.png";
      }
   }
}
