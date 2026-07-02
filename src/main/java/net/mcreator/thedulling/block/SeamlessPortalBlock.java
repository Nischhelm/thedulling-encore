package net.mcreator.thedulling.block;

import net.mcreator.thedulling.SeamlessPortalClientCache;
import net.mcreator.thedulling.SeamlessPortalData;
import net.mcreator.thedulling.SeamlessPortalMath;
import net.mcreator.thedulling.SeamlessPortalNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SeamlessPortalBlock extends Block {
   public static final DirectionProperty FACING = BlockStateProperties.FACING;
   public static final DirectionProperty ROTATION = DirectionProperty.create("rotation", direction -> direction.getAxis().isHorizontal());

   public SeamlessPortalBlock() {
      super(
         Properties.of()
            .noCollission()
            .noOcclusion()
            .lightLevel(state -> 10)
            .sound(SoundType.GLASS)
            .strength(-1.0F, 3600000.0F)
            .pushReaction(PushReaction.BLOCK)
      );
      this.registerDefaultState(
         (BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(ROTATION, Direction.NORTH)
      );
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction facing = context.getClickedFace();
      Direction rotation = context.getHorizontalDirection();
      if (!rotation.getAxis().isHorizontal()) {
         rotation = Direction.NORTH;
      }

      return (BlockState)((BlockState)this.defaultBlockState().setValue(FACING, facing)).setValue(ROTATION, rotation);
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, ROTATION});
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      SeamlessPortalMath.PortalPose pose = SeamlessPortalMath.poseFromBlock(level, pos);
      AABB box = SeamlessPortalMath.portalAabb(pose, 0.035);
      return Shapes.box(
         box.minX - (double)pos.getX(),
         box.minY - (double)pos.getY(),
         box.minZ - (double)pos.getZ(),
         box.maxX - (double)pos.getX(),
         box.maxY - (double)pos.getY(),
         box.maxZ - (double)pos.getZ()
      );
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return Shapes.empty();
   }

   public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
      return true;
   }

   public boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
      return true;
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      return true;
   }

   public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
   }

   public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
      if (!level.isClientSide() && state.getBlock() != newState.getBlock() && level instanceof ServerLevel serverLevel) {
         SeamlessPortalData data = SeamlessPortalData.get(serverLevel.getServer());
         data.unlink(serverLevel, pos);
         SeamlessPortalNetwork.syncToAllInLevel(serverLevel);
      }

      super.onRemove(state, level, pos, newState, movedByPiston);
   }

   public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
      if (random.nextInt(18) == 0) {
         if (!SeamlessPortalClientCache.isLinked(level.dimension().location(), pos)) {
            ParticleType<?> type = (ParticleType<?>)BuiltInRegistries.PARTICLE_TYPE.get(ResourceLocation.fromNamespaceAndPath("thedulling", "ripple"));
            if (type instanceof SimpleParticleType ripple) {
               SeamlessPortalMath.PortalPose pose = SeamlessPortalMath.poseFromBlock(level, pos);
               double localX = (random.nextDouble() * 2.0 - 1.0) * pose.width() * 0.5;
               double localY = (random.nextDouble() * 2.0 - 1.0) * pose.height() * 0.5;
               double localNormal = 0.045 + random.nextDouble() * 0.04;
               Vec3 particlePos = pose.center().add(pose.right().scale(localX)).add(pose.up().scale(localY)).add(pose.normal().scale(localNormal));
               double speed = 0.006 + random.nextDouble() * 0.012;
               level.addParticle(ripple, particlePos.x, particlePos.y, particlePos.z, pose.normal().x * speed, pose.normal().y * speed, pose.normal().z * speed);
            }
         }
      }
   }
}
