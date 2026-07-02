package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.util.ElderwoodWeaponEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

public class ElderwoodSwordItem extends SwordItem {
   public ElderwoodSwordItem() {
      super(new Tier() {
         public int getUses() {
            return 1018;
         }

         public float getSpeed() {
            return 7.0F;
         }

         public float getAttackDamageBonus() {
            return 2.0F;
         }

         public int getLevel() {
            return 2;
         }

         public int getEnchantmentValue() {
            return 12;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack(Items.EMERALD)});
         }
      }, 3, -2.1F, new Properties());
   }

   public boolean hurtEnemy(ItemStack itemstack, LivingEntity target, LivingEntity attacker) {
      boolean retval = super.hurtEnemy(itemstack, target, attacker);
      ElderwoodWeaponEffects.trySpawnHitXp(itemstack, target, attacker);
      return retval;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.elderwood_sword.description_0"));
   }
}
