package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;

public class CosmicGoldAxeItem extends AxeItem {
   private static final UUID BLOCK_REACH_UUID = UUID.fromString("2c6f0c64-9c8b-4e9d-9e12-5e3e0f4e3a7a");
   private static final int LOW_LIGHT_MAX = 6;
   private static final int SLOW_DUR_TICKS = 100;
   private static final double BONUS_RATIO = 0.5;

   public CosmicGoldAxeItem() {
      super(new Tier() {
         public int getUses() {
            return 4320;
         }

         public float getSpeed() {
            return 16.0F;
         }

         public float getAttackDamageBonus() {
            return 12.0F;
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
      }, 1.0F, -2.8F, new Properties().fireResistant());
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

   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      boolean result = super.hurtEnemy(stack, target, attacker);
      if (attacker.level().isClientSide) {
         return result;
      } else {
         boolean fullyCharged = true;
         if (attacker instanceof Player player) {
            fullyCharged = player.getAttackStrengthScale(0.0F) >= 0.99F;
            if (fullyCharged) {
               player.heal(2.0F);
            }
         }

         if (fullyCharged && target.isAlive()) {
            BlockPos attackerPos = attacker.blockPosition();
            boolean dark = attacker.level().getMaxLocalRawBrightness(attackerPos) <= 6;
            boolean applySlow;
            int amplifier;
            if (dark) {
               applySlow = true;
               amplifier = 1;
            } else {
               applySlow = attacker.getRandom().nextBoolean();
               amplifier = 0;
            }

            if (applySlow) {
               target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, amplifier, false, true, true));
            }
         }

         if (target.isAlive() && target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
            double baseAttack = attacker.getAttribute(Attributes.ATTACK_DAMAGE) != null ? attacker.getAttribute(Attributes.ATTACK_DAMAGE).getValue() : 1.0;
            float extraDamage = Math.max(1.0F, (float)(baseAttack * 0.5));
            if (attacker instanceof Player playerx) {
               target.hurt(playerx.damageSources().playerAttack(playerx), extraDamage);
            } else {
               target.hurt(attacker.damageSources().mobAttack(attacker), extraDamage);
            }
         }

         if (!target.isAlive()) {
            attacker.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
         }

         return result;
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.cosmic_gold_axe.description_0"));
      list.add(Component.literal("Also has the abilities of the Shadow and Sacred Axes."));
   }
}
