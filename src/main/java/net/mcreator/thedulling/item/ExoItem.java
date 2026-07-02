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

public abstract class ExoItem extends ArmorItem {
   private static final UUID[] MANA_BONUS_UUIDS = new UUID[]{
      UUID.fromString("8c94fc33-bdd4-4fb9-a9ff-7b9668f95ce1"),
      UUID.fromString("6b0ea7d1-8612-4b8d-8467-59a90119fe8d"),
      UUID.fromString("fd6dfbe8-7110-433a-ac78-91271f2e63de"),
      UUID.fromString("4ca5c68d-d7dd-49f4-9cc6-b526b06d4551")
   };
   private final Type exoType;

   public ExoItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 22;
         }

         public int getDefenseForType(Type type) {
            return new int[]{3, 4, 5, 3}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 13;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "item.armor.equip_elytra"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.RAW_ENTROPITE.get())});
         }

         public String getName() {
            return "exo";
         }

         public float getToughness() {
            return 0.5F;
         }

         public float getKnockbackResistance() {
            return 0.0F;
         }
      }, type, properties);
      this.exoType = type;
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      if (slot == this.exoType.getSlot()) {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(super.getDefaultAttributeModifiers(slot));
         builder.put(
            (Attribute)ThedullingModAttributes.MANA.get(),
            new AttributeModifier(MANA_BONUS_UUIDS[this.exoType.getSlot().getIndex()], "Exo max mana bonus", 3.0, Operation.ADDITION)
         );
         return builder.build();
      } else {
         return super.getDefaultAttributeModifiers(slot);
      }
   }

   public static class Boots extends ExoItem {
      public Boots() {
         super(Type.BOOTS, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.exo_boots.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/astralarmor_layer_1.png";
      }
   }

   public static class Chestplate extends ExoItem {
      public Chestplate() {
         super(Type.CHESTPLATE, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.exo_chestplate.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/astralarmor_layer_1.png";
      }
   }

   public static class Helmet extends ExoItem {
      public Helmet() {
         super(Type.HELMET, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.exo_helmet.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/astralarmor_layer_1.png";
      }
   }

   public static class Leggings extends ExoItem {
      public Leggings() {
         super(Type.LEGGINGS, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.exo_leggings.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/astralarmor_layer_2.png";
      }
   }
}
