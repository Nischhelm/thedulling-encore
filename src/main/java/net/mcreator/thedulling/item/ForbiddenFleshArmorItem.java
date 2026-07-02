package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

public abstract class ForbiddenFleshArmorItem extends ArmorItem {
   private static final UUID HELMET_HEALTH_UUID = UUID.fromString("51a5f4f8-2cc4-4f42-a1c5-3f4d0f5e9a11");
   private static final UUID CHEST_HEALTH_UUID = UUID.fromString("a9c7b4d2-6c2b-4fb2-9e7c-0a3bf0f4d622");
   private static final UUID LEGS_HEALTH_UUID = UUID.fromString("c3b8e3b1-5f6f-4f28-9c13-8f4a3c9b7e33");
   private static final UUID BOOTS_HEALTH_UUID = UUID.fromString("f7d2c4a1-3b8f-4fd3-9a2e-1c5e0d2a9b44");
   private static final UUID HELMET_WARMTH_UUID = UUID.fromString("8c2f8e1a-0f7a-4c2b-b1d3-111111111111");
   private static final UUID CHEST_WARMTH_UUID = UUID.fromString("8c2f8e1a-0f7a-4c2b-b1d3-222222222222");
   private static final UUID LEGS_WARMTH_UUID = UUID.fromString("8c2f8e1a-0f7a-4c2b-b1d3-333333333333");
   private static final UUID BOOTS_WARMTH_UUID = UUID.fromString("8c2f8e1a-0f7a-4c2b-b1d3-444444444444");
   private static final UUID HELMET_DAMAGE_UUID = UUID.fromString("cf53d9f5-5b4f-42bb-9881-6b0111111111");
   private static final UUID CHEST_DAMAGE_UUID = UUID.fromString("cf53d9f5-5b4f-42bb-9881-6b0222222222");
   private static final UUID LEGS_DAMAGE_UUID = UUID.fromString("cf53d9f5-5b4f-42bb-9881-6b0333333333");
   private static final UUID BOOTS_DAMAGE_UUID = UUID.fromString("cf53d9f5-5b4f-42bb-9881-6b0444444444");
   private static final double HEALTH_PENALTY_PER_PIECE = -2.0;
   private static final double WARMTH_BONUS_PER_PIECE = 0.25;
   private static final double MELEE_DAMAGE_BONUS_PER_PIECE = 0.2;

   public ForbiddenFleshArmorItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 36;
         }

         public int getDefenseForType(Type type) {
            return new int[]{4, 5, 5, 4}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 20;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft","item.armor.equip_leather"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.STARSTRICKEN_FLESH.get())});
         }

         public String getName() {
            return "forbidden_flesh_armor";
         }

         public float getToughness() {
            return 0.5F;
         }

         public float getKnockbackResistance() {
            return 0.0F;
         }
      }, type, properties.stacksTo(1));
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
      if (slot != this.getType().getSlot()) {
         return base;
      } else {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(base);
         UUID healthUuid;
         UUID warmthUuid;
         UUID damageUuid;
         switch (this.getType()) {
            case HELMET:
               healthUuid = HELMET_HEALTH_UUID;
               warmthUuid = HELMET_WARMTH_UUID;
               damageUuid = HELMET_DAMAGE_UUID;
               break;
            case CHESTPLATE:
               healthUuid = CHEST_HEALTH_UUID;
               warmthUuid = CHEST_WARMTH_UUID;
               damageUuid = CHEST_DAMAGE_UUID;
               break;
            case LEGGINGS:
               healthUuid = LEGS_HEALTH_UUID;
               warmthUuid = LEGS_WARMTH_UUID;
               damageUuid = LEGS_DAMAGE_UUID;
               break;
            case BOOTS:
               healthUuid = BOOTS_HEALTH_UUID;
               warmthUuid = BOOTS_WARMTH_UUID;
               damageUuid = BOOTS_DAMAGE_UUID;
               break;
            default:
               healthUuid = HELMET_HEALTH_UUID;
               warmthUuid = HELMET_WARMTH_UUID;
               damageUuid = HELMET_DAMAGE_UUID;
         }

         builder.put(Attributes.MAX_HEALTH, new AttributeModifier(healthUuid, "Forbidden flesh health penalty", -2.0, Operation.ADDITION));
         builder.put(
            (Attribute)ThedullingModAttributes.WARMTH.get(), new AttributeModifier(warmthUuid, "Forbidden flesh warmth bonus", 0.25, Operation.ADDITION)
         );
         builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(damageUuid, "Forbidden flesh melee damage bonus", 0.2, Operation.MULTIPLY_BASE));
         return builder.build();
      }
   }

   public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.literal("RAGE.").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}));
   }

   public static class Boots extends ForbiddenFleshArmorItem {
      public Boots() {
         super(Type.BOOTS, new Properties());
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/forbiddenfleshfinal_layer_1.png";
      }
   }

   public static class Chestplate extends ForbiddenFleshArmorItem {
      public Chestplate() {
         super(Type.CHESTPLATE, new Properties());
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/forbiddenfleshfinal_layer_1.png";
      }
   }

   public static class Helmet extends ForbiddenFleshArmorItem {
      public Helmet() {
         super(Type.HELMET, new Properties());
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/forbiddenfleshfinal_layer_1.png";
      }
   }

   public static class Leggings extends ForbiddenFleshArmorItem {
      public Leggings() {
         super(Type.LEGGINGS, new Properties());
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/forbiddenfleshfinal_layer_2.png";
      }
   }
}
