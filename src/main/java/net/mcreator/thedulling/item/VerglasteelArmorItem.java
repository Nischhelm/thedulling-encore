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

public abstract class VerglasteelArmorItem extends ArmorItem {
   private static final UUID HELMET_WARMTH_UUID = UUID.fromString("2d2e9f39-0e2a-4b58-9e6d-111111111111");
   private static final UUID CHEST_WARMTH_UUID = UUID.fromString("2d2e9f39-0e2a-4b58-9e6d-222222222222");
   private static final UUID LEGS_WARMTH_UUID = UUID.fromString("2d2e9f39-0e2a-4b58-9e6d-333333333333");
   private static final UUID BOOTS_WARMTH_UUID = UUID.fromString("2d2e9f39-0e2a-4b58-9e6d-444444444444");

   public VerglasteelArmorItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 56;
         }

         public int getDefenseForType(Type type) {
            return new int[]{3, 6, 8, 3}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 9;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft","item.armor.equip_netherite"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.VERGLASTEEL_INGOT.get())});
         }

         public String getName() {
            return "verglasteel_armor";
         }

         public float getToughness() {
            return 3.0F;
         }

         public float getKnockbackResistance() {
            return 0.1F;
         }
      }, type, properties);
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
      if (slot != this.getType().getSlot()) {
         return base;
      } else {
         UUID uuid = switch (this.getType()) {
            case HELMET -> HELMET_WARMTH_UUID;
            case CHESTPLATE -> CHEST_WARMTH_UUID;
            case LEGGINGS -> LEGS_WARMTH_UUID;
            case BOOTS -> BOOTS_WARMTH_UUID;
            default -> HELMET_WARMTH_UUID;
         };
         Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
         b.putAll(base);
         b.put((Attribute)ThedullingModAttributes.WARMTH.get(), new AttributeModifier(uuid, "Verglasteel warmth bonus", 1.0, Operation.ADDITION));
         return b.build();
      }
   }

   public static class Boots extends VerglasteelArmorItem {
      public Boots() {
         super(Type.BOOTS, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.verglasteel_armor_boots.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/verglas_layer_1.png";
      }
   }

   public static class Chestplate extends VerglasteelArmorItem {
      public Chestplate() {
         super(Type.CHESTPLATE, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.verglasteel_armor_chestplate.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/verglas_layer_1.png";
      }
   }

   public static class Helmet extends VerglasteelArmorItem {
      public Helmet() {
         super(Type.HELMET, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.verglasteel_armor_helmet.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/verglas_layer_1.png";
      }
   }

   public static class Leggings extends VerglasteelArmorItem {
      public Leggings() {
         super(Type.LEGGINGS, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.verglasteel_armor_leggings.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/verglas_layer_2.png";
      }
   }
}
