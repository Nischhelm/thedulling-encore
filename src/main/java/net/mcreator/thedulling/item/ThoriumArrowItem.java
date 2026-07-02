package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.entity.ThoriumArrowProjectileEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.AbstractProjectileDispenseBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

public class ThoriumArrowItem extends ArrowItem {
   public ThoriumArrowItem() {
      super(new Properties().stacksTo(64).rarity(Rarity.COMMON));
      DispenserBlock.registerBehavior(
         this,
         new AbstractProjectileDispenseBehavior() {
            protected Projectile getProjectile(Level level, Position position, ItemStack stack) {
               ThoriumArrowProjectileEntity arrow = new ThoriumArrowProjectileEntity(
                  (EntityType<? extends ThoriumArrowProjectileEntity>)ThedullingModEntities.THORIUM_ARROW_PROJECTILE.get(), level
               );
               arrow.setPos(position.x(), position.y(), position.z());
               arrow.pickup = Pickup.ALLOWED;
               return arrow;
            }
         }
      );
   }

   public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter) {
      return new ThoriumArrowProjectileEntity(
         (EntityType<? extends ThoriumArrowProjectileEntity>)ThedullingModEntities.THORIUM_ARROW_PROJECTILE.get(), shooter, level
      );
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.thorium_arrow.description_0"));
   }
}
