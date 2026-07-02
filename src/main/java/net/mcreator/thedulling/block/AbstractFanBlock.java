package net.mcreator.thedulling.block;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public abstract class AbstractFanBlock extends DirectionalBlock {
   public static final DirectionProperty FACING = DirectionalBlock.FACING;
   private final boolean vacuum;

   protected AbstractFanBlock(boolean vacuum) {
      super(Properties.of().sound(SoundType.STONE).strength(2.0F).requiresCorrectToolForDrops());
      this.vacuum = vacuum;
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
   }

   public final boolean isVacuumFan() {
      return this.vacuum;
   }

   @Nullable
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return (BlockState)this.defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING});
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public boolean canConnectRedstone(BlockState state, BlockGetter world, BlockPos pos, Direction side) {
      return true;
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
      super.onPlace(state, level, pos, oldState, moving);
      if (!level.isClientSide) {
         level.scheduleTick(pos, this, 1);
      }
   }

   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean moving) {
      super.neighborChanged(state, level, pos, neighborBlock, neighborPos, moving);
      if (!level.isClientSide) {
         level.scheduleTick(pos, this, 1);
      }
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      int power = level.getBestNeighborSignal(pos);
      if (power > 0) {
         this.applyFanForce(state, level, pos, power);
         level.scheduleTick(pos, this, 1);
      }
   }

   private void applyFanForce(BlockState state, ServerLevel level, BlockPos pos, int power) {
      Direction facing = (Direction)state.getValue(FACING);
      Vec3 facingVector = Vec3.atLowerCornerOf(facing.getNormal()).normalize();
      double range = (double)Mth.clamp(power, 1, 15);
      Vec3 fanCenter = Vec3.atCenterOf(pos);
      AABB streamBox = makeStreamBox(fanCenter, facing, range);

      for (Entity entity : level.getEntitiesOfClass(Entity.class, streamBox, entityx -> entityx.isAlive() && !entityx.isSpectator())) {
         if (!entity.blockPosition().equals(pos)) {
            Vec3 entityCenter = entity.position().add(0.0, (double)entity.getBbHeight() * 0.5, 0.0);
            Vec3 fromFan = entityCenter.subtract(fanCenter);
            double along = fromFan.dot(facingVector);
            if (!(along < 0.35) && !(along > range + 0.75)) {
               Vec3 closestOnAxis = fanCenter.add(facingVector.scale(along));
               double perpendicularDistance = entityCenter.distanceTo(closestOnAxis);
               double allowedWidth = 0.85 + Math.min((double)entity.getBbWidth(), 1.5) * 0.5;
               if (!(perpendicularDistance > allowedWidth) && !isBlocked(level, fanCenter, facingVector, entityCenter, entity)) {
                  double knockbackResistance = 0.0;
                  if (entity instanceof LivingEntity) {
                     LivingEntity livingEntity = (LivingEntity)entity;
                     knockbackResistance = livingEntity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                     if (knockbackResistance >= 1.0) {
                        continue;
                     }
                  }

                  double powerFactor = (double)power / 15.0;
                  double distanceFactor = Mth.clamp(1.0 - along / Math.max(1.0, range) * 0.55, 0.35, 1.0);
                  double force = (0.025 + 0.095 * powerFactor) * distanceFactor;
                  force *= Mth.clamp(1.0 - knockbackResistance, 0.0, 1.0);
                  Vec3 forceDirection = this.vacuum ? facingVector.scale(-1.0) : facingVector;
                  if (this.vacuum && along < 0.9) {
                     force *= Mth.clamp(along / 0.9, 0.0, 1.0);
                  }

                  Vec3 addedMotion = forceDirection.scale(force);
                  entity.setDeltaMovement(entity.getDeltaMovement().add(addedMotion));
                  entity.hasImpulse = true;
                  if (entity instanceof ServerPlayer serverPlayer) {
                     serverPlayer.hurtMarked = true;
                  }

                  if (addedMotion.y > 0.0) {
                     entity.fallDistance = 0.0F;
                  }
               }
            }
         }
      }
   }

   private static AABB makeStreamBox(Vec3 fanCenter, Direction facing, double range) {
      Vec3 facingVector = Vec3.atLowerCornerOf(facing.getNormal()).normalize();
      Vec3 start = fanCenter.add(facingVector.scale(0.5));
      Vec3 end = fanCenter.add(facingVector.scale(range + 0.5));
      double minX = Math.min(start.x, end.x);
      double minY = Math.min(start.y, end.y);
      double minZ = Math.min(start.z, end.z);
      double maxX = Math.max(start.x, end.x);
      double maxY = Math.max(start.y, end.y);
      double maxZ = Math.max(start.z, end.z);
      double halfWidth = 0.9;
      if (facing.getAxis() != Axis.X) {
         minX -= halfWidth;
         maxX += halfWidth;
      }

      if (facing.getAxis() != Axis.Y) {
         minY -= halfWidth;
         maxY += halfWidth;
      }

      if (facing.getAxis() != Axis.Z) {
         minZ -= halfWidth;
         maxZ += halfWidth;
      }

      return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
   }

   private static boolean isBlocked(ServerLevel level, Vec3 fanCenter, Vec3 facingVector, Vec3 entityCenter, Entity entity) {
      Vec3 start = fanCenter.add(facingVector.scale(0.58));
      BlockHitResult hit = level.clip(new ClipContext(start, entityCenter, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, entity));
      return hit.getType() != Type.MISS;
   }
}
