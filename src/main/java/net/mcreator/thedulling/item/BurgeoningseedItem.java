package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.BurgeoningBloomHelper;
import net.mcreator.thedulling.MatriarchQuestManager;
import net.mcreator.thedulling.MatriarchQuestRegistry;
import net.mcreator.thedulling.MatriarchTravelFlags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class BurgeoningseedItem extends Item {
   public BurgeoningseedItem() {
      super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.burgeoningseed.description_0"));
   }

   public InteractionResult useOn(UseOnContext context) {
      Level level = context.getLevel();
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      } else if (!(level instanceof ServerLevel serverLevel)) {
         return InteractionResult.FAIL;
      } else {
         BlockPos clickedPos = context.getClickedPos();
         Direction face = context.getClickedFace();
         BlockPos seedPos = clickedPos.relative(face);
         BlockPos groundPos = seedPos.below();
         boolean success = BurgeoningBloomHelper.tryBloom(serverLevel, groundPos, serverLevel.getRandom());
         if (!success) {
            if (context.getPlayer() instanceof ServerPlayer player) {
               player.displayClientMessage(Component.literal("The seed cannot grow here.").withStyle(ChatFormatting.RED), true);
            }

            return InteractionResult.FAIL;
         } else {
            if (context.getPlayer() instanceof ServerPlayer player
               && MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.PLANT_BURGEONING_SEED.getId())) {
               MatriarchTravelFlags.markPlantedBurgeoningSeed(player);
            }

            if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
               context.getItemInHand().shrink(1);
            }

            return InteractionResult.CONSUME;
         }
      }
   }
}
