package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;

public abstract class LeafItem extends ArmorItem {
   private static final UUID LEAF_HELMET_MANA_UUID = UUID.fromString("e1f6d2f1-4f1e-4e6b-9f0c-2a6c4e1b1001");
   private static final UUID LEAF_CHEST_MANA_UUID = UUID.fromString("e1f6d2f1-4f1e-4e6b-9f0c-2a6c4e1b1002");
   private static final UUID LEAF_LEGS_MANA_UUID = UUID.fromString("e1f6d2f1-4f1e-4e6b-9f0c-2a6c4e1b1003");
   private static final UUID LEAF_BOOTS_MANA_UUID = UUID.fromString("e1f6d2f1-4f1e-4e6b-9f0c-2a6c4e1b1004");
   private final Type leafType;

   public LeafItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 10;
         }

         public int getDefenseForType(Type type) {
            return new int[]{1, 2, 3, 1}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 9;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft","block.big_dripleaf.break"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.HALLOWED_LEAF.get())});
         }

         public String getName() {
            return "leaf";
         }

         public float getToughness() {
            return 0.0F;
         }

         public float getKnockbackResistance() {
            return 0.0F;
         }
      }, type, properties);
      this.leafType = type;
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Multimap<Attribute, AttributeModifier> superMap = super.getAttributeModifiers(slot, stack);
      if (slot != this.leafType.getSlot()) {
         return superMap;
      } else {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(superMap);
         builder.put(
            (Attribute)ThedullingModAttributes.MANA.get(), new AttributeModifier(getManaUuidForSlot(slot), "Leaf armor mana bonus", 1.0, Operation.ADDITION)
         );
         return builder.build();
      }
   }

   private static UUID getManaUuidForSlot(EquipmentSlot slot) {
      switch (slot) {
         case HEAD:
            return LEAF_HELMET_MANA_UUID;
         case CHEST:
            return LEAF_CHEST_MANA_UUID;
         case LEGS:
            return LEAF_LEGS_MANA_UUID;
         case FEET:
            return LEAF_BOOTS_MANA_UUID;
         default:
            return LEAF_HELMET_MANA_UUID;
      }
   }

   public void onArmorTick(ItemStack stack, Level level, Player player) {
      super.onArmorTick(stack, level, player);
      if (!level.isClientSide) {
         if (this.leafType == Type.HELMET) {
            if (isWearingFullLeafSet(player)) {
               BlockPos onPos = player.getOnPos();
               if (level.getBlockState(onPos).is(Blocks.GRASS_BLOCK)) {
                  MobEffectInstance current = player.getEffect((MobEffect)ThedullingModMobEffects.MANA_REGENERATION.get());
                  if (current == null || current.getDuration() <= 20) {
                     player.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.MANA_REGENERATION.get(), 80, 0, false, true));
                  }
               }
            }
         }
      }
   }

   private static boolean isWearingFullLeafSet(Player player) {
      return player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof LeafItem
         && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof LeafItem
         && player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof LeafItem
         && player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof LeafItem;
   }

   public static class Boots extends LeafItem {
      public Boots() {
         super(Type.BOOTS, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.leaf_boots.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/leafarmor_layer_1.png";
      }
   }

   public static class Chestplate extends LeafItem {
      public Chestplate() {
         super(Type.CHESTPLATE, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.leaf_chestplate.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/leafarmor_layer_1.png";
      }
   }

   public static class Helmet extends LeafItem {
      public Helmet() {
         super(Type.HELMET, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.leaf_helmet.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/leafarmor_layer_1.png";
      }
   }

   public static class Leggings extends LeafItem {
      public Leggings() {
         super(Type.LEGGINGS, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.leaf_leggings.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/leafarmor_layer_2.png";
      }
   }
}
