package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.world.LostInterfoldColdHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class VerglasteelSwordItem extends SwordItem {
   public VerglasteelSwordItem() {
      super(new Tier() {
         public int getUses() {
            return 2441;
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
            return 16;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.VERGLASTEEL_INGOT.get())});
         }
      }, 3, -2.4F, new Properties().fireResistant());
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.verglasteel_sword.description_0"));
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      boolean result = super.hurtEnemy(stack, target, attacker);
      if (!attacker.level().isClientSide && attacker instanceof ServerPlayer sp && (!target.isAlive() || target.getHealth() <= 0.0F)) {
         LostInterfoldColdHandler.restoreCold(sp, 2);
      }

      return result;
   }
}
