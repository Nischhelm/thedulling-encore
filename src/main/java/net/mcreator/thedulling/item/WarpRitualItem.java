package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.block.RitualCoreBlock;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class WarpRitualItem extends Item {
   public WarpRitualItem() {
      super(new Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.warp_ritual.description_0"));
   }

   public InteractionResult useOn(UseOnContext ctx) {
      Level level = ctx.getLevel();
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (!(level instanceof ServerLevel sl)) {
         return InteractionResult.PASS;
      } else {
         Player player = ctx.getPlayer();
         if (player == null) {
            return InteractionResult.PASS;
         } else {
            BlockPos corePos = ctx.getClickedPos();
            BlockState coreState = level.getBlockState(corePos);
            if (!(coreState.getBlock() instanceof RitualCoreBlock)) {
               return InteractionResult.PASS;
            } else if (coreState.hasProperty(RitualCoreBlock.RITUALREADY) && (Boolean)coreState.getValue(RitualCoreBlock.RITUALREADY)) {
               BlockPos sacrificePos = corePos.above();
               BlockState sacrificeState = level.getBlockState(sacrificePos);
               if (!sacrificeState.is((Block)ThedullingModBlocks.WARP_SACRIFICE.get())) {
                  return InteractionResult.PASS;
               } else {
                  ItemStack ritualStack = ctx.getItemInHand();
                  if (!player.getAbilities().instabuild) {
                     ritualStack.shrink(1);
                  }

                  level.destroyBlock(sacrificePos, false);
                  double r = 32.0;
                  AABB box = new AABB(corePos).inflate(r);
                  double tx = (double)corePos.getX() + 0.5;
                  double ty = (double)corePos.getY() + 1.0;
                  double tz = (double)corePos.getZ() + 0.5;

                  for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, ent -> ent.isAlive() && !(ent instanceof Player))) {
                     e.teleportTo(tx, ty, tz);
                     e.setDeltaMovement(0.0, 0.0, 0.0);
                     e.hurtMarked = true;
                  }

                  return InteractionResult.CONSUME;
               }
            } else {
               return InteractionResult.PASS;
            }
         }
      }
   }
}
