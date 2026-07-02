package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.entity.DrifterEyeProjectileEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class DrifterEyeItem extends Item {
   public DrifterEyeItem() {
      super(new Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!level.isClientSide) {
         DrifterEyeProjectileEntity projectile = new DrifterEyeProjectileEntity(level, player);
         projectile.setItem(new ItemStack(this));
         projectile.setReturnToOwner(!player.getAbilities().instabuild);
         projectile.setThrownFromOffhand(hand == InteractionHand.OFF_HAND);
         projectile.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
         projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.65F, 0.35F);
         level.addFreshEntity(projectile);
      }

      player.getCooldowns().addCooldown(this, 8);
      if (!player.getAbilities().instabuild) {
         stack.shrink(1);
      }

      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.drifter_eye.description_0"));
   }
}
