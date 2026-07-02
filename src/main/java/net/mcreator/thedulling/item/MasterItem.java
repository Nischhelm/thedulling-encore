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
import net.minecraft.world.entity.player.Player;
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

public abstract class MasterItem extends ArmorItem {
   private static final UUID HELMET_MANA_UUID = UUID.fromString("3c2a7e91-4a5e-4e30-9e68-85bbf157a101");
   private static final UUID CHESTPLATE_MANA_UUID = UUID.fromString("aa2eb3d8-f23f-4f05-a6f0-d4c585f3a102");
   private static final UUID LEGGINGS_MANA_UUID = UUID.fromString("0f7f29ea-cfb7-47b4-8dc0-0df0c6f8a103");
   private static final UUID BOOTS_MANA_UUID = UUID.fromString("62f12b7d-8725-4d29-b637-d54f8f99a104");
   private static final UUID FULL_SET_MANA_COST_UUID = UUID.fromString("94e471f9-2ff0-4f02-9c50-5c9c5ff7a105");

   public MasterItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 56;
         }

         public int getDefenseForType(Type type) {
            return new int[]{3, 6, 8, 3}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 24;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "item.armor.equip_diamond"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.STAIN_FRAGMENT.get())});
         }

         public String getName() {
            return "master";
         }

         public float getToughness() {
            return 2.0F;
         }

         public float getKnockbackResistance() {
            return 0.0F;
         }
      }, type, properties);
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
      if (slot != this.type.getSlot()) {
         return base;
      } else {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(base);
         builder.put(
            (Attribute)ThedullingModAttributes.MANA.get(),
            new AttributeModifier(getManaUuidForType(this.type), "Master armor mana bonus", 4.0, Operation.ADDITION)
         );
         return builder.build();
      }
   }

   private static UUID getManaUuidForType(Type type) {
      if (type == Type.HELMET) {
         return HELMET_MANA_UUID;
      } else if (type == Type.CHESTPLATE) {
         return CHESTPLATE_MANA_UUID;
      } else {
         return type == Type.LEGGINGS ? LEGGINGS_MANA_UUID : BOOTS_MANA_UUID;
      }
   }

   private static boolean isWearingFullSet(Player player) {
      return player.getItemBySlot(EquipmentSlot.HEAD).getItem() == ThedullingModItems.MASTER_HELMET.get()
         && player.getItemBySlot(EquipmentSlot.CHEST).getItem() == ThedullingModItems.MASTER_CHESTPLATE.get()
         && player.getItemBySlot(EquipmentSlot.LEGS).getItem() == ThedullingModItems.MASTER_LEGGINGS.get()
         && player.getItemBySlot(EquipmentSlot.FEET).getItem() == ThedullingModItems.MASTER_BOOTS.get();
   }

   private static void updateFullSetBonus(Player player) {
      if (player != null) {
         if (player.getAttribute((Attribute)ThedullingModAttributes.MANA_COST.get()) != null) {
            boolean fullSet = isWearingFullSet(player);
            boolean hasModifier = player.getAttribute((Attribute)ThedullingModAttributes.MANA_COST.get()).getModifier(FULL_SET_MANA_COST_UUID) != null;
            if (fullSet && !hasModifier) {
               player.getAttribute((Attribute)ThedullingModAttributes.MANA_COST.get())
                  .addTransientModifier(new AttributeModifier(FULL_SET_MANA_COST_UUID, "Master full set mana cost reduction", -1.0, Operation.ADDITION));
            } else if (!fullSet && hasModifier) {
               player.getAttribute((Attribute)ThedullingModAttributes.MANA_COST.get()).removeModifier(FULL_SET_MANA_COST_UUID);
            }
         }
      }
   }

   public void onArmorTick(ItemStack stack, Level level, Player player) {
      super.onArmorTick(stack, level, player);
      if (!level.isClientSide()) {
         updateFullSetBonus(player);
      }
   }

   public static class Boots extends MasterItem {
      public Boots() {
         super(Type.BOOTS, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.master_boots.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/masterarmor_layer_1.png";
      }
   }

   public static class Chestplate extends MasterItem {
      public Chestplate() {
         super(Type.CHESTPLATE, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.master_chestplate.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/masterarmor_layer_1.png";
      }
   }

   public static class Helmet extends MasterItem {
      public Helmet() {
         super(Type.HELMET, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.master_helmet.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/masterarmor_layer_1.png";
      }
   }

   public static class Leggings extends MasterItem {
      public Leggings() {
         super(Type.LEGGINGS, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.master_leggings.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/masterarmor_layer_2.png";
      }
   }
}
