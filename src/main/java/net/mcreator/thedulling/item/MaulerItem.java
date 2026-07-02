package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class MaulerItem extends SwordItem {
   public MaulerItem() {
      super(new Tier() {
         public int getUses() {
            return 2007;
         }

         public float getSpeed() {
            return 4.0F;
         }

         public float getAttackDamageBonus() {
            return 4.0F;
         }

         public int getLevel() {
            return 0;
         }

         public int getEnchantmentValue() {
            return 9;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.STARSTRICKEN_FLESH.get())});
         }
      }, 3, -2.2F, new Properties());
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      boolean base = super.hurtEnemy(stack, target, attacker);
      if (!target.level().isClientSide) {
         double atk = attacker.getAttribute(Attributes.ATTACK_DAMAGE) != null ? attacker.getAttribute(Attributes.ATTACK_DAMAGE).getValue() : 1.0;
         float raw = (float)atk;
         double armorVal = 0.0;
         double toughness = 0.0;
         if (target.getAttributes().hasAttribute(Attributes.ARMOR) && target.getAttribute(Attributes.ARMOR) != null) {
            armorVal = target.getAttribute(Attributes.ARMOR).getValue();
         }

         if (target.getAttributes().hasAttribute(Attributes.ARMOR_TOUGHNESS) && target.getAttribute(Attributes.ARMOR_TOUGHNESS) != null) {
            toughness = target.getAttribute(Attributes.ARMOR_TOUGHNESS).getValue();
         }

         float finalFull = CombatRules.getDamageAfterAbsorb(raw, (float)armorVal, (float)toughness);
         float finalReducedArmor = CombatRules.getDamageAfterAbsorb(raw, (float)(armorVal * 0.8), (float)toughness);
         float extra = Math.max(0.0F, finalReducedArmor - finalFull);
         if (extra > 0.01F) {
            if (attacker instanceof Player p) {
               target.hurt(p.damageSources().playerAttack(p), extra);
            } else {
               target.hurt(attacker.damageSources().mobAttack(attacker), extra);
            }
         }
      }

      return base;
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
      super.appendHoverText(stack, level, tooltip, flag);
      tooltip.add(Component.literal("Ignores 20% of enemy armor."));
   }
}
