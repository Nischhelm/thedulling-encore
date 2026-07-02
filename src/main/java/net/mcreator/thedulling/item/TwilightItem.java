package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.InfectionStateData;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class TwilightItem extends Item {
   private static final int USE_TICKS = 40;
   private static final int COOLDOWN_TICKS = 20;
   private static final int CLEAR_BELOW = 200;

   public TwilightItem() {
      super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
   }

   public UseAnim getUseAnimation(ItemStack itemstack) {
      return UseAnim.BOW;
   }

   public int getUseDuration(ItemStack stack) {
      return 40;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!level.dimension().equals(Level.OVERWORLD)) {
         if (!level.isClientSide) {
            player.displayClientMessage(Component.literal("Wrong dimension, moron.").withStyle(ChatFormatting.RED), false);
         }

         return InteractionResultHolder.pass(stack);
      } else if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.pass(stack);
      } else {
         if (!level.isClientSide && level instanceof ServerLevel sl) {
            DullingWorldData data = DullingWorldData.get(sl);
            if (!data.isEclipseModeActive()) {
               player.displayClientMessage(Component.literal("There's no eclipse to reverse, moron.").withStyle(ChatFormatting.RED), false);
               return InteractionResultHolder.pass(stack);
            }
         }

         player.startUsingItem(hand);
         return InteractionResultHolder.consume(stack);
      }
   }

   public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
      if (level.isClientSide) {
         return stack;
      } else if (user instanceof Player player) {
         if (!level.dimension().equals(Level.OVERWORLD)) {
            player.displayClientMessage(Component.literal("Wrong dimension, moron.").withStyle(ChatFormatting.RED), false);
            return stack;
         } else {
            ServerLevel sl = (ServerLevel)level;
            DullingWorldData data = DullingWorldData.get(sl);
            if (!data.isEclipseModeActive()) {
               player.displayClientMessage(Component.literal("There's no eclipse to reverse, moron.").withStyle(ChatFormatting.RED), false);
               return stack;
            } else {
               int total = data.getTotalDullingChunks();
               if (total >= 200) {
                  int need = total - 199;
                  player.displayClientMessage(
                     Component.literal("The Dulling is too powerful to free the sun from its grasp.").withStyle(ChatFormatting.RED), false
                  );
                  player.displayClientMessage(
                     Component.literal("Cleanse " + need + " more chunk" + (need == 1 ? "" : "s") + " to bring it below 200.").withStyle(ChatFormatting.RED),
                     false
                  );
                  return stack;
               } else {
                  data.clearEclipseMode();
                  InfectionStateData.setArmageddonActive(sl, true);
                  player.getCooldowns().addCooldown(this, 20);
                  return stack;
               }
            }
         }
      } else {
         return stack;
      }
   }

   @OnlyIn(Dist.CLIENT)
   public boolean isFoil(ItemStack itemstack) {
      return true;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.twilight.description_0"));
   }
}
