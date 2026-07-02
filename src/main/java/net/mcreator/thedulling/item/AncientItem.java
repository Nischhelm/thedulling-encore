package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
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

public abstract class AncientItem extends ArmorItem {
   private static final String INK_CLOUD_COOLDOWN_TAG = "thedulling_ancient_ink_cloud_cd";
   private static final UUID[] MANA_BONUS_UUIDS = new UUID[]{
      UUID.fromString("81c7b172-1b46-4e9f-aac0-ec2d78d28201"),
      UUID.fromString("8f17f12b-05c6-4757-9de6-1f410865a23f"),
      UUID.fromString("353e0c0b-1c46-4f14-a0fb-4d3158b5e7b8"),
      UUID.fromString("7f8e17fc-57a3-49a6-8b83-bfd8dc444e0f")
   };
   private final Type ancientType;

   public AncientItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 21;
         }

         public int getDefenseForType(Type type) {
            return new int[]{2, 3, 4, 2}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 21;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.slime.squish"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModBlocks.ELDRITCH_FUNGUS.get())});
         }

         public String getName() {
            return "ancient";
         }

         public float getToughness() {
            return 0.0F;
         }

         public float getKnockbackResistance() {
            return 0.0F;
         }
      }, type, properties);
      this.ancientType = type;
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getDefaultAttributeModifiers(slot));
      if (slot == this.ancientType.getSlot()) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA.get(),
            new AttributeModifier(MANA_BONUS_UUIDS[slot.getIndex()], "Ancient armor mana bonus", 3.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }

   private static boolean isWearingFullSet(Player player) {
      ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
      ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
      ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
      ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
      return head.getItem() instanceof AncientItem
         && chest.getItem() instanceof AncientItem
         && legs.getItem() instanceof AncientItem
         && feet.getItem() instanceof AncientItem;
   }

   private static void tryTriggerInkCloud(Level level, Player player) {
      if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
         if (isWearingFullSet(player)) {
            if (player.isAlive()) {
               if (!(player.getHealth() > player.getMaxHealth() * 0.5F)) {
                  long now = level.getGameTime();
                  long nextReady = player.getPersistentData().getLong("thedulling_ancient_ink_cloud_cd");
                  if (now >= nextReady) {
                     player.getPersistentData().putLong("thedulling_ancient_ink_cloud_cd", now + 600L);
                     level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SQUID_SQUIRT, SoundSource.PLAYERS, 1.2F, 1.0F);
                     serverLevel.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1.0, player.getZ(), 60, 1.0, 0.8, 1.0, 0.04);
                     player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 600, 0, false, true));
                     player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1, false, true));
                     player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1, false, true));

                     for (LivingEntity target : level.getEntitiesOfClass(
                        LivingEntity.class, player.getBoundingBox().inflate(6.0, 2.0, 6.0), e -> e.isAlive() && e != player
                     )) {
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 1, false, true));
                        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 300, 0, false, true));
                     }
                  }
               }
            }
         }
      }
   }

   public static class Boots extends AncientItem {
      public Boots() {
         super(Type.BOOTS, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.ancient_boots.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/ancient_layer_1.png";
      }
   }

   public static class Chestplate extends AncientItem {
      public Chestplate() {
         super(Type.CHESTPLATE, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.ancient_chestplate.description_0"));
      }

      public void onArmorTick(ItemStack itemstack, Level world, Player entity) {
         super.onArmorTick(itemstack, world, entity);
         AncientItem.tryTriggerInkCloud(world, entity);
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/ancient_layer_1.png";
      }
   }

   public static class Helmet extends AncientItem {
      public Helmet() {
         super(Type.HELMET, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.ancient_helmet.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/ancient_layer_1.png";
      }
   }

   public static class Leggings extends AncientItem {
      public Leggings() {
         super(Type.LEGGINGS, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.ancient_leggings.description_0"));
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/ancient_layer_2.png";
      }
   }
}
