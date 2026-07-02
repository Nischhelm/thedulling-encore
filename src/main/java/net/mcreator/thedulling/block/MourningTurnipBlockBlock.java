package net.mcreator.thedulling.block;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class MourningTurnipBlockBlock extends Block {
   private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 6.0, 13.0);

   public MourningTurnipBlockBlock() {
      super(Properties.of().sound(SoundType.HARD_CROP).strength(0.4F, 0.0F).noOcclusion().isRedstoneConductor((bs, br, bp) -> false));
   }

   public void appendHoverText(ItemStack itemstack, BlockGetter level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("block.thedulling.mourning_turnip.description_0"));
   }

   public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
      return true;
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 0;
   }

   public VoxelShape getVisualShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
      return Shapes.empty();
   }

   public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      return level.getBlockState(pos.below()).is((Block)ThedullingModBlocks.BLACK_DIRT.get());
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return direction == Direction.DOWN && !this.canSurvive(state, level, pos)
         ? Blocks.AIR.defaultBlockState()
         : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      ItemStack held = player.getItemInHand(hand);
      if (!(held.getItem() instanceof ShearsItem)) {
         return super.use(state, level, pos, player, hand, hit);
      } else {
         if (!level.isClientSide) {
            this.shearHarvest((ServerLevel)level, pos, state);
            held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
         }

         return InteractionResult.sidedSuccess(level.isClientSide);
      }
   }

   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos fromPos, boolean isMoving) {
      super.neighborChanged(state, level, pos, neighborBlock, fromPos, isMoving);
      if (!level.isClientSide) {
         if (pos.distManhattan(fromPos) == 1) {
            BlockState dispenserState = level.getBlockState(fromPos);
            if (dispenserState.getBlock() instanceof DispenserBlock) {
               if ((Boolean)dispenserState.getValue(DispenserBlock.TRIGGERED)) {
                  Direction facing = (Direction)dispenserState.getValue(DispenserBlock.FACING);
                  if (fromPos.relative(facing).equals(pos)) {
                     if (level.getBlockEntity(fromPos) instanceof DispenserBlockEntity dispenser) {
                        for (int var12 = 0; var12 < dispenser.getContainerSize(); var12++) {
                           ItemStack stack = dispenser.getItem(var12);
                           if (!stack.isEmpty() && stack.getItem() instanceof ShearsItem) {
                              this.shearHarvest((ServerLevel)level, pos, state);
                              if (stack.hurt(1, level.random, null)) {
                                 stack.shrink(1);
                                 stack.setDamageValue(0);
                              }

                              dispenser.setItem(var12, stack);
                              dispenser.setChanged();
                              break;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void shearHarvest(ServerLevel level, BlockPos pos, BlockState state) {
      level.playSound(null, pos, state.getSoundType().getBreakSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
      level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
      Block.popResource(level, pos, new ItemStack(((Block)ThedullingModBlocks.MOURNING_TURNIP_PLANT.get()).asItem(), 2));
   }
}
