package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class ShadowAxeItem extends AxeItem {
   private static final int LOW_LIGHT_MAX = 6;
   private static final int SLOW_DUR_TICKS = 100;
   private static final double BONUS_RATIO = 0.5;

   public ShadowAxeItem() {
      super(new Tier() {
         public int getUses() {
            return 2731;
         }

         public float getSpeed() {
            return 11.0F;
         }

         public float getAttackDamageBonus() {
            return 9.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 32;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.SHADOW_STEEL.get())});
         }
      }, 1.0F, -3.0F, new Properties());
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      boolean base = super.hurtEnemy(stack, target, attacker);
      Level level = attacker.level();
      if (level.isClientSide) {
         return base;
      } else {
         boolean canApplySlowness = true;
         if (attacker instanceof Player p) {
            float charge = p.getAttackStrengthScale(0.5F);
            if (charge < 0.99F) {
               canApplySlowness = false;
            }
         }

         if (canApplySlowness) {
            BlockPos aPos = attacker.blockPosition();
            boolean isDark = level.getMaxLocalRawBrightness(aPos) <= 6;
            boolean applySlow;
            int amplifier;
            if (isDark) {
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

         if (target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
            double baseAtk = attacker.getAttribute(Attributes.ATTACK_DAMAGE) != null ? attacker.getAttribute(Attributes.ATTACK_DAMAGE).getValue() : 1.0;
            float extra = (float)Math.max(1.0, baseAtk * 0.5);
            if (attacker instanceof Player px) {
               target.hurt(px.damageSources().playerAttack(px), extra);
            } else {
               target.hurt(attacker.damageSources().mobAttack(attacker), extra);
            }
         }

         return base;
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.shadow_axe.description_0"));
   }
}
