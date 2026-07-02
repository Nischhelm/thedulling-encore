package net.mcreator.thedulling.block;

import net.mcreator.thedulling.entity.ActiveSecurityBlockEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;

public class SecurityBlockBlock extends Block {
   public static final BooleanProperty FRIENDLY = BooleanProperty.create("friendly");

   public SecurityBlockBlock() {
      super(Properties.of().sound(SoundType.STONE).strength(9.0F).requiresCorrectToolForDrops());
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FRIENDLY, false));
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return (BlockState)this.defaultBlockState().setValue(FRIENDLY, false);
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FRIENDLY});
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
      super.onPlace(state, level, pos, oldState, isMoving);
      if (!level.isClientSide && !oldState.is(this)) {
         int initialDelay = 1 + Math.floorMod(pos.hashCode(), 5);
         level.scheduleTick(pos, this, initialDelay);
      }
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      if (!level.isClientSide && placer instanceof Player) {
         BlockState friendlyState = (BlockState)state.setValue(FRIENDLY, true);
         level.setBlock(pos, friendlyState, 3);
         level.scheduleTick(pos, this, 1);
      }
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if (level.getBlockState(pos).getBlock() == this) {
         level.scheduleTick(pos, this, 5);
         boolean friendly = (Boolean)state.getValue(FRIENDLY);
         LivingEntity target = ActiveSecurityBlockEntity.findNearestValidTarget(level, Vec3.atCenterOf(pos), friendly, 4.0);
         if (target != null) {
            ActiveSecurityBlockEntity active = (ActiveSecurityBlockEntity)((EntityType)ThedullingModEntities.ACTIVE_SECURITY_BLOCK.get()).create(level);
            if (active != null) {
               active.setFriendly(friendly);
               active.setSecurityTarget(target);
               active.moveTo((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 0.0F, 0.0F);
               level.removeBlock(pos, false);
               level.addFreshEntity(active);
            }
         }
      }
   }
}
