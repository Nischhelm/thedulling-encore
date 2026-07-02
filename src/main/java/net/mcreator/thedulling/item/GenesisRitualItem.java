package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.block.RitualCoreBlock;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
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

public class GenesisRitualItem extends Item {
   public GenesisRitualItem() {
      super(new Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.genesis_ritual.description_0"));
   }

   public InteractionResult useOn(UseOnContext ctx) {
      Level level = ctx.getLevel();
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (level instanceof ServerLevel sl) {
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
               if (!sacrificeState.is((Block)ThedullingModBlocks.HEARTHWALKER_EGG.get())) {
                  return InteractionResult.PASS;
               } else {
                  ItemStack stack = ctx.getItemInHand();
                  if (!player.getAbilities().instabuild) {
                     stack.shrink(1);
                  }

                  level.destroyBlock(sacrificePos, false);
                  LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(sl);
                  if (bolt != null) {
                     bolt.setVisualOnly(true);
                     bolt.moveTo((double)corePos.getX() + 0.5, (double)corePos.getY() + 1.0, (double)corePos.getZ() + 0.5);
                     sl.addFreshEntity(bolt);
                  }

                  Entity hearthwalker = ((EntityType)ThedullingModEntities.HEARTHWALKER.get()).create(sl);
                  if (hearthwalker != null) {
                     hearthwalker.moveTo(
                        (double)sacrificePos.getX() + 0.5, (double)sacrificePos.getY(), (double)sacrificePos.getZ() + 0.5, player.getYRot() + 180.0F, 0.0F
                     );
                     sl.addFreshEntity(hearthwalker);
                     clearBlocksInsideEntityHitbox(sl, hearthwalker, corePos);
                  }

                  return InteractionResult.CONSUME;
               }
            } else {
               return InteractionResult.PASS;
            }
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   private static void clearBlocksInsideEntityHitbox(ServerLevel level, Entity entity, BlockPos protectedCorePos) {
      AABB box = entity.getBoundingBox().inflate(0.1);
      int minX = Mth.floor(box.minX);
      int minY = Mth.floor(box.minY);
      int minZ = Mth.floor(box.minZ);
      int maxX = Mth.floor(box.maxX);
      int maxY = Mth.floor(box.maxY);
      int maxZ = Mth.floor(box.maxZ);

      for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
         if (!pos.equals(protectedCorePos) && level.isInWorldBounds(pos)) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()
               && level.getBlockEntity(pos) == null
               && !(state.getDestroySpeed(level, pos) < 0.0F)
               && !state.getCollisionShape(level, pos).isEmpty()) {
               level.destroyBlock(pos, false);
            }
         }
      }
   }
}
