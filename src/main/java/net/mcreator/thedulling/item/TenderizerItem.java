package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class TenderizerItem extends AxeItem {
   public TenderizerItem() {
      super(new Tier() {
         public int getUses() {
            return 1900;
         }

         public float getSpeed() {
            return 4.0F;
         }

         public float getAttackDamageBonus() {
            return 16.0F;
         }

         public int getLevel() {
            return 2;
         }

         public int getEnchantmentValue() {
            return 2;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.STARSTRICKEN_FLESH.get())});
         }
      }, 2.0F, -3.0F, new Properties());
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      boolean result = super.hurtEnemy(stack, target, attacker);
      if (!attacker.level().isClientSide && attacker instanceof Player player && !player.getAbilities().instabuild) {
         float strength = player.getAttackStrengthScale(0.5F);
         float scale = 0.2F + strength * strength * 0.8F;
         float baseSelfDamage = 9.0F;
         float selfDamage = baseSelfDamage * scale;
         attacker.hurt(attacker.damageSources().mobAttack(attacker), selfDamage);
      }

      return result;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.tenderizer.description_0"));
   }
}
