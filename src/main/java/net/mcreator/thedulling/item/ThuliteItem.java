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
import net.minecraft.world.entity.ExperienceOrb;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public abstract class ThuliteItem extends ArmorItem {
   private static final UUID THULITE_HELMET_MANA_UUID = UUID.fromString("5c2eb0b6-f354-4d59-8f26-7b2dbda40101");
   private static final UUID THULITE_CHEST_MANA_UUID = UUID.fromString("5c2eb0b6-f354-4d59-8f26-7b2dbda40102");
   private static final UUID THULITE_LEGS_MANA_UUID = UUID.fromString("5c2eb0b6-f354-4d59-8f26-7b2dbda40103");
   private static final UUID THULITE_BOOTS_MANA_UUID = UUID.fromString("5c2eb0b6-f354-4d59-8f26-7b2dbda40104");
   private static final double ORB_PULL_RADIUS = 16.0;
   private static final double ORB_PULL_STRENGTH = 0.2;
   private final Type thuliteType;

   public ThuliteItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 24;
         }

         public int getDefenseForType(Type type) {
            return new int[]{2, 4, 5, 2}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 17;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "item.armor.equip_iron"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.THULITE_SHARD.get())});
         }

         public String getName() {
            return "thulite";
         }

         public float getToughness() {
            return 0.5F;
         }

         public float getKnockbackResistance() {
            return 0.0F;
         }
      }, type, properties);
      this.thuliteType = type;
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Multimap<Attribute, AttributeModifier> superMap = super.getAttributeModifiers(slot, stack);
      if (slot != this.thuliteType.getSlot()) {
         return superMap;
      } else {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(superMap);
         builder.put(
            (Attribute)ThedullingModAttributes.MANA.get(), new AttributeModifier(getManaUuidForSlot(slot), "Thulite armor mana bonus", 2.0, Operation.ADDITION)
         );
         return builder.build();
      }
   }

   private static UUID getManaUuidForSlot(EquipmentSlot slot) {
      switch (slot) {
         case HEAD:
            return THULITE_HELMET_MANA_UUID;
         case CHEST:
            return THULITE_CHEST_MANA_UUID;
         case LEGS:
            return THULITE_LEGS_MANA_UUID;
         case FEET:
            return THULITE_BOOTS_MANA_UUID;
         default:
            return THULITE_HELMET_MANA_UUID;
      }
   }

   public void onArmorTick(ItemStack stack, Level level, Player player) {
      super.onArmorTick(stack, level, player);
      if (!level.isClientSide) {
         if (this.thuliteType == Type.HELMET) {
            if (isWearingFullThuliteSet(player)) {
               Vec3 target = player.getEyePosition();
               AABB box = player.getBoundingBox().inflate(16.0);

               for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, box, o -> o.isAlive())) {
                  Vec3 orbPos = orb.position().add(0.0, 0.5, 0.0);
                  Vec3 delta = target.subtract(orbPos);
                  double dist = delta.length();
                  if (!(dist <= 1.0E-4) && !(dist > 16.0)) {
                     double strengthFactor = 1.0 - dist / 16.0;
                     double accel = strengthFactor * strengthFactor * 0.2;
                     Vec3 motion = orb.getDeltaMovement().add(delta.normalize().scale(accel));
                     orb.setDeltaMovement(motion);
                     orb.hasImpulse = true;
                  }
               }
            }
         }
      }
   }

   private static boolean isWearingFullThuliteSet(Player player) {
      return player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ThuliteItem
         && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ThuliteItem
         && player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof ThuliteItem
         && player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof ThuliteItem;
   }

   public static class Boots extends ThuliteItem {
      public Boots() {
         super(Type.BOOTS, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.thulite_boots.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/thulitearmor_layer_1.png";
      }
   }

   public static class Chestplate extends ThuliteItem {
      public Chestplate() {
         super(Type.CHESTPLATE, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.thulite_chestplate.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/thulitearmor_layer_1.png";
      }
   }

   public static class Helmet extends ThuliteItem {
      public Helmet() {
         super(Type.HELMET, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.thulite_helmet.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/thulitearmor_layer_1.png";
      }
   }

   public static class Leggings extends ThuliteItem {
      public Leggings() {
         super(Type.LEGGINGS, new Properties());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.thulite_leggings.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/thulitearmor_layer_2.png";
      }
   }
}
