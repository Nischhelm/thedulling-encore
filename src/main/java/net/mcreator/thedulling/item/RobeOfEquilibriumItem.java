package net.mcreator.thedulling.item;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

public abstract class RobeOfEquilibriumItem extends ArmorItem {
   private static final String TAG_LAST_ROBE_TICK = "RobeOfEquilibriumLastTick";
   private static final String TAG_SEEN_BENEFICIAL = "RobeOfEquilibriumSeenBeneficial";

   public RobeOfEquilibriumItem(Type type, Properties properties) {
      super(new ArmorMaterial() {
         public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * 60;
         }

         public int getDefenseForType(Type type) {
            return new int[]{2, 4, 12, 2}[type.getSlot().getIndex()];
         }

         public int getEnchantmentValue() {
            return 25;
         }

         public SoundEvent getEquipSound() {
            return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft","item.armor.equip_leather"));
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.CELESTIAL_DIAMOND.get())});
         }

         public String getName() {
            return "robe_of_equilibrium";
         }

         public float getToughness() {
            return 4.0F;
         }

         public float getKnockbackResistance() {
            return 0.3F;
         }
      }, type, properties);
   }

   private static Set<String> decodeEffectSet(String raw) {
      Set<String> out = new HashSet<>();
      if (raw != null && !raw.isEmpty()) {
         for (String part : raw.split(",")) {
            if (!part.isEmpty()) {
               out.add(part);
            }
         }

         return out;
      } else {
         return out;
      }
   }

   private static String encodeEffectSet(Set<String> set) {
      return String.join(",", set);
   }

   private static int amplifyDurationByHalf(int duration) {
      long boosted = Math.round((double)duration * 1.75);
      return (int)Math.min(2147483647L, Math.max((long)duration, boosted));
   }

   public static class Chestplate extends RobeOfEquilibriumItem {
      private static final UUID MAX_HEALTH_MODIFIER_UUID = UUID.fromString("8e4b62c8-0e0d-4c0c-9a0c-3b779c1f4791");
      private static final AttributeModifier MAX_HEALTH_MODIFIER = new AttributeModifier(
         MAX_HEALTH_MODIFIER_UUID, "Robe of Equilibrium health bonus", 2.0, Operation.ADDITION
      );

      public Chestplate() {
         super(Type.CHESTPLATE, new Properties().fireResistant());
      }

      public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
         super.appendHoverText(itemstack, level, list, flag);
         list.add(Component.translatable("item.thedulling.robe_of_equilibrium_chestplate.description_0"));
      }

      public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
         return stack.getDamageValue() < stack.getMaxDamage() - 1;
      }

      public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
         if (!entity.level().isClientSide) {
            int nextFlightTick = flightTicks + 1;
            if (nextFlightTick % 20 == 0) {
               stack.hurtAndBreak(1, entity, e -> e.broadcastBreakEvent(EquipmentSlot.CHEST));
            }
         }

         return true;
      }

      public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
         return "thedulling:textures/models/armor/robeofequilibrium_layer_1.png";
      }

      public void onArmorTick(ItemStack stack, Level level, Player player) {
         super.onArmorTick(stack, level, player);
         if (!level.isClientSide) {
            CompoundTag data = player.getPersistentData();
            long lastTick = data.getLong("RobeOfEquilibriumLastTick");
            Set<String> previousBeneficial = (Set<String>)(lastTick == (long)player.tickCount - 1L
               ? RobeOfEquilibriumItem.decodeEffectSet(data.getString("RobeOfEquilibriumSeenBeneficial"))
               : new HashSet<>());
            Set<String> currentBeneficial = new HashSet<>();
            ArrayList<MobEffect> toRemove = new ArrayList<>();

            for (MobEffectInstance instance : new ArrayList<>(player.getActiveEffects())) {
               MobEffect effect = instance.getEffect();
               ResourceLocation id = ForgeRegistries.MOB_EFFECTS.getKey(effect);
               if (id != null) {
                  if (!effect.isBeneficial()) {
                     toRemove.add(effect);
                  } else {
                     String key = id.toString();
                     currentBeneficial.add(key);
                     if (!previousBeneficial.contains(key)) {
                        player.addEffect(
                           new MobEffectInstance(
                              effect,
                              RobeOfEquilibriumItem.amplifyDurationByHalf(instance.getDuration()),
                              instance.getAmplifier(),
                              instance.isAmbient(),
                              instance.isVisible(),
                              instance.showIcon()
                           )
                        );
                     }
                  }
               }
            }

            for (MobEffect effect : toRemove) {
               player.removeEffect(effect);
            }

            data.putLong("RobeOfEquilibriumLastTick", (long)player.tickCount);
            data.putString("RobeOfEquilibriumSeenBeneficial", RobeOfEquilibriumItem.encodeEffectSet(currentBeneficial));
            int light = level.getMaxLocalRawBrightness(player.blockPosition());
            if (light < 7) {
               MobEffectInstance current = player.getEffect(MobEffects.DAMAGE_BOOST);
               if (current == null || current.getAmplifier() < 1 || current.getDuration() <= 10) {
                  player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 1, false, false, true));
               }
            } else if (player.hasEffect(MobEffects.DAMAGE_BOOST)) {
               player.removeEffect(MobEffects.DAMAGE_BOOST);
            }

            AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
               if (light > 7) {
                  if (!maxHealth.hasModifier(MAX_HEALTH_MODIFIER)) {
                     maxHealth.addTransientModifier(MAX_HEALTH_MODIFIER);
                  }
               } else if (maxHealth.hasModifier(MAX_HEALTH_MODIFIER)) {
                  maxHealth.removeModifier(MAX_HEALTH_MODIFIER_UUID);
               }
            }
         }
      }

      public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
         super.inventoryTick(stack, level, entity, slotId, isSelected);
         if (!level.isClientSide && entity instanceof Player player) {
            AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
               boolean wearingThis = player.getItemBySlot(EquipmentSlot.CHEST).getItem() == this;
               if (!wearingThis && maxHealth.hasModifier(MAX_HEALTH_MODIFIER)) {
                  maxHealth.removeModifier(MAX_HEALTH_MODIFIER_UUID);
               }
            }
         }
      }
   }
}
