package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.event.ShadowEchoStrikeManager;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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

public class ShadowSwordItem extends SwordItem {
   private static final int LOW_LIGHT_MAX = 6;
   private static final int ECHO_DELAY_TICKS = 20;
   private static final int ECHO_COOLDOWN_TICKS = 20;
   private static final double ECHO_RATIO = 0.5;

   public ShadowSwordItem() {
      super(new Tier() {
         public int getUses() {
            return 2731;
         }

         public float getSpeed() {
            return 6.0F;
         }

         public float getAttackDamageBonus() {
            return 5.0F;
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
      }, 3, -2.4F, new Properties());
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
      boolean base = super.hurtEnemy(stack, victim, attacker);
      Level level = attacker.level();
      if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
         BlockPos attackerPos = attacker.blockPosition();
         boolean dark = level.getMaxLocalRawBrightness(attackerPos) <= 6;
         if (!dark) {
            return base;
         } else {
            if (attacker instanceof Player player) {
               if (player.getAttackStrengthScale(0.5F) < 0.99F) {
                  return base;
               }

               if (player.getCooldowns().isOnCooldown(this)) {
                  return base;
               }
            }

            double attackDamage = attacker.getAttribute(Attributes.ATTACK_DAMAGE) != null ? attacker.getAttribute(Attributes.ATTACK_DAMAGE).getValue() : 1.0;
            float echoDamage = Math.max(1.0F, (float)(attackDamage * 0.5));
            ShadowEchoStrikeManager.scheduleEcho(serverLevel, attacker, victim, echoDamage, 20);
            if (attacker instanceof Player player) {
               player.getCooldowns().addCooldown(this, 20);
            }

            return base;
         }
      } else {
         return base;
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.shadow_sword.description_0"));
   }
}
