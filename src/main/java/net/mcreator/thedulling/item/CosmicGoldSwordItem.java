package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.event.ShadowEchoStrikeManager;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;

public class CosmicGoldSwordItem extends SwordItem {
   private static final UUID BLOCK_REACH_UUID = UUID.fromString("6d7e2b3a-6b8c-4a8f-9c7f-2e2b8c4f1b21");
   private static final int LOW_LIGHT_MAX = 6;
   private static final int ECHO_DELAY_TICKS = 20;
   private static final int ECHO_COOLDOWN_TICKS = 20;
   private static final double ECHO_RATIO = 0.5;

   public CosmicGoldSwordItem() {
      super(new Tier() {
         public int getUses() {
            return 4320;
         }

         public float getSpeed() {
            return 16.0F;
         }

         public float getAttackDamageBonus() {
            return 8.0F;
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
      }, 3, -2.4F, new Properties().fireResistant());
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
      Level level = attacker.level();
      if (level.isClientSide) {
         return result;
      } else {
         target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.ARMOR_CRUSH.get(), 100, 0));
         boolean fullyCharged = true;
         if (attacker instanceof Player player) {
            fullyCharged = player.getAttackStrengthScale(0.0F) >= 0.99F;
            if (fullyCharged) {
               player.heal(1.0F);
            }
         }

         if (!fullyCharged) {
            return result;
         } else if (level instanceof ServerLevel serverLevel) {
            BlockPos attackerPos = attacker.blockPosition();
            boolean dark = level.getMaxLocalRawBrightness(attackerPos) <= 6;
            if (!dark) {
               return result;
            } else {
               if (attacker instanceof Player playerx && playerx.getCooldowns().isOnCooldown(this)) {
                  return result;
               }

               double attackDamage = attacker.getAttribute(Attributes.ATTACK_DAMAGE) != null ? attacker.getAttribute(Attributes.ATTACK_DAMAGE).getValue() : 1.0;
               float echoDamage = Math.max(1.0F, (float)(attackDamage * 0.5));
               ShadowEchoStrikeManager.scheduleEcho(serverLevel, attacker, target, echoDamage, 20);
               if (attacker instanceof Player playerx) {
                  playerx.getCooldowns().addCooldown(this, 20);
               }

               return result;
            }
         } else {
            return result;
         }
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.cosmic_gold_sword.description_0"));
      list.add(Component.literal("Also has the abilities of the Shadow and Sacred Swords."));
   }
}
