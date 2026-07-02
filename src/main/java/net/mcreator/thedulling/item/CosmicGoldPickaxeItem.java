package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeMod;

public class CosmicGoldPickaxeItem extends PickaxeItem {
   private static final UUID BLOCK_REACH_UUID = UUID.fromString("8f2e4a4d-4c25-4c1b-9a8d-2c9d7b2a1c10");
   private static final int COSMIC_EFFECT_DURATION = 100;
   private static final int LOOK_THRESHOLD = 80;
   private static final TagKey<Block> DULLBLOCK_TAG = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("minecraft", "dullblock"));

   public CosmicGoldPickaxeItem() {
      super(new Tier() {
         public int getUses() {
            return 4320;
         }

         public float getSpeed() {
            return 16.0F;
         }

         public float getAttackDamageBonus() {
            return 7.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 33;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.COSMIC_GOLD_INGOT.get())});
         }
      }, 1, -2.8F, new Properties().fireResistant());
   }

   public float getDestroySpeed(ItemStack stack, BlockState state) {
      float base = super.getDestroySpeed(stack, state);
      return state.is(DULLBLOCK_TAG) ? base * 2.0F : base;
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
      super.inventoryTick(stack, level, entity, slot, selected);
      if (!level.isClientSide) {
         if (entity instanceof LivingEntity living) {
            boolean holdingThis = living.getMainHandItem() == stack || living.getOffhandItem() == stack;
            if (holdingThis) {
               if (living.isCrouching()) {
                  clearCosmicMotionEffects(living);
               } else {
                  float pitch = living.getXRot();
                  if (pitch <= -80.0F) {
                     refreshEffect(living, MobEffects.LEVITATION);
                     living.removeEffect(MobEffects.SLOW_FALLING);
                  } else if (pitch >= 80.0F) {
                     refreshEffect(living, MobEffects.SLOW_FALLING);
                     living.removeEffect(MobEffects.LEVITATION);
                  }
               }
            }
         }
      }
   }

   private static void refreshEffect(LivingEntity living, MobEffect effect) {
      MobEffectInstance current = living.getEffect(effect);
      if (current == null || current.getDuration() < 60 || current.getAmplifier() != 0) {
         living.addEffect(new MobEffectInstance(effect, 100, 0, false, false, true));
      }
   }

   private static void clearCosmicMotionEffects(LivingEntity living) {
      living.removeEffect(MobEffects.LEVITATION);
      living.removeEffect(MobEffects.SLOW_FALLING);
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Multimap<Attribute, AttributeModifier> original = super.getDefaultAttributeModifiers(slot);
      if (slot != EquipmentSlot.MAINHAND) {
         return original;
      } else {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(original);
         builder.put((Attribute)ForgeMod.BLOCK_REACH.get(), new AttributeModifier(BLOCK_REACH_UUID, "Cosmic Gold block reach", 0.5, Operation.MULTIPLY_TOTAL));
         return builder.build();
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.literal("Look up to gain Levitation, look down to gain Slow Falling, crouch to disable."));
      list.add(Component.literal("Also has the abilities of the Shadow and Sacred Pickaxes."));
   }
}
