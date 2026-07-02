package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.MarkOfTheKeresSummonManager;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class MarkOfTheKeresItem extends Item {
   public MarkOfTheKeresItem() {
      super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!level.isClientSide) {
         level.playSound(
            null, player.getX(), player.getY(), player.getZ(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.8F, 0.4F + level.random.nextFloat() * 0.1F
         );
         if (!player.getAbilities().instabuild) {
            stack.shrink(1);
         }

         MarkOfTheKeresSummonManager.schedule(player.getUUID());
      }

      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.mark_of_the_keres.description_0"));
   }
}
