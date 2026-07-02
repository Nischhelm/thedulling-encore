package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.procedures.ThoriumRapierLivingEntityIsHitWithToolProcedure;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

public class ThoriumRapierItem extends SwordItem {
   public ThoriumRapierItem() {
      super(new Tier() {
         public int getUses() {
            return 750;
         }

         public float getSpeed() {
            return 0.0F;
         }

         public float getAttackDamageBonus() {
            return 1.0F;
         }

         public int getLevel() {
            return 0;
         }

         public int getEnchantmentValue() {
            return 22;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of();
         }
      }, 3, -2.0F, new Properties());
   }

   public boolean hurtEnemy(ItemStack itemstack, LivingEntity entity, LivingEntity sourceentity) {
      boolean retval = super.hurtEnemy(itemstack, entity, sourceentity);
      ThoriumRapierLivingEntityIsHitWithToolProcedure.execute(entity);
      return retval;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.thorium_rapier.description_0"));
   }
}
