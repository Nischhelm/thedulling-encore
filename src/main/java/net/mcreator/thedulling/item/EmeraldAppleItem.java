package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.ManaPlayerData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class EmeraldAppleItem extends Item {
   public EmeraldAppleItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.EPIC).food(new Builder().nutrition(4).saturationMod(0.3F).alwaysEat().build()));
   }

   @OnlyIn(Dist.CLIENT)
   public boolean isFoil(ItemStack itemstack) {
      return true;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (ManaPlayerData.hasConsumedEmeraldApple(player)) {
         if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable("item.thedulling.emerald_apple.already_used"), true);
         }

         return InteractionResultHolder.fail(stack);
      } else {
         return super.use(level, player, hand);
      }
   }

   public ItemStack finishUsingItem(ItemStack itemstack, Level level, LivingEntity entity) {
      ItemStack result = super.finishUsingItem(itemstack, level, entity);
      if (!level.isClientSide() && entity instanceof ServerPlayer serverPlayer && !ManaPlayerData.hasConsumedEmeraldApple(serverPlayer)) {
         ManaPlayerData.markConsumedEmeraldApple(serverPlayer);
         ManaPlayerData.addPermanentMana(serverPlayer, 4);
         ManaPlayerData.refillToFull(serverPlayer);
         ManaPlayerData.sync(serverPlayer);
      }

      return result;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.emerald_apple.description_0"));
   }
}
