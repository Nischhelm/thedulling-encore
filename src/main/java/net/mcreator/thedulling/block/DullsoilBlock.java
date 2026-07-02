package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.procedures.DullsoilOnBoneMealSuccessProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DullsoilBlock extends Block implements BonemealableBlock {
   private static final int CHECK_INTERVAL_TICKS = 5;
   private static final float SPAWN_CHANCE_PER_CHECK = 0.15F;
   private static final double NO_PROTECTOR_RADIUS = 6.0;
   private static final String TAG_LAST_DULLSOIL_CHECK = "thedulling_last_dullsoil_check";

   public DullsoilBlock() {
      super(Properties.of().sound(SoundType.ROOTED_DIRT).strength(2.0F, 1.0F));
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public boolean isValidBonemealTarget(LevelReader worldIn, BlockPos pos, BlockState blockstate, boolean clientSide) {
      return true;
   }

   public boolean isBonemealSuccess(Level world, RandomSource random, BlockPos pos, BlockState blockstate) {
      return true;
   }

   public void performBonemeal(ServerLevel world, RandomSource random, BlockPos pos, BlockState blockstate) {
      DullsoilOnBoneMealSuccessProcedure.execute(world, (double)pos.getX(), (double)pos.getY(), (double)pos.getZ());
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
      super.onPlace(state, level, pos, oldState, isMoving);
      if (!oldState.is(state.getBlock())) {
         if (!level.isClientSide) {
            if (level instanceof ServerLevel sl) {
               BlockPos above = pos.above();
               if (sl.getBlockState(above).isAir()) {
                  if (sl.getRandom().nextInt(8) == 0) {
                     sl.setBlock(above, ((Block)ThedullingModBlocks.GELSTALK.get()).defaultBlockState(), 3);
                  }
               }
            }
         }
      }
   }

   public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
      super.stepOn(level, pos, state, entity);
      if (!level.isClientSide) {
         if (level instanceof ServerLevel sl) {
            if (entity instanceof LivingEntity le) {
               if (!hasDullAttribute(le)) {
                  long now = sl.getGameTime();
                  long last = entity.getPersistentData().getLong("thedulling_last_dullsoil_check");
                  if (now - last >= 5L) {
                     entity.getPersistentData().putLong("thedulling_last_dullsoil_check", now);
                     RandomSource random = sl.getRandom();
                     if (!(random.nextFloat() >= 0.15F)) {
                        BlockPos spawnBase = pickNearbyDullsoilSpawnBase(sl, pos, random);
                        if (spawnBase != null) {
                           if (sl.getEntitiesOfClass(
                                 Mob.class,
                                 new AABB(
                                    entity.getX() - 6.0,
                                    entity.getY() - 3.0,
                                    entity.getZ() - 6.0,
                                    entity.getX() + 6.0,
                                    entity.getY() + 3.0,
                                    entity.getZ() + 6.0
                                 ),
                                 m -> m.isAlive() && m.getType() == ThedullingModEntities.PROTECTOR.get()
                              )
                              .isEmpty()) {
                              spawnProtectorAt(sl, spawnBase, random);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean hasDullAttribute(LivingEntity entity) {
      AttributeInstance inst = entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
      return inst != null;
   }

   private static BlockPos pickNearbyDullsoilSpawnBase(ServerLevel level, BlockPos triggerDullsoilPos, RandomSource random) {
      for (int attempts = 0; attempts < 12; attempts++) {
         int dx = random.nextInt(5) - 2;
         int dz = random.nextInt(5) - 2;
         if (dx != 0 || dz != 0) {
            int adx = Math.abs(dx);
            int adz = Math.abs(dz);
            int cheb = Math.max(adx, adz);
            if (cheb >= 1 && cheb <= 2) {
               BlockPos base = triggerDullsoilPos.offset(dx, 0, dz);
               if (level.isLoaded(base) && !base.equals(triggerDullsoilPos) && level.getBlockState(base).is((Block)ThedullingModBlocks.DULLSOIL.get())) {
                  BlockPos spawnPos = base.above();
                  BlockPos headPos = base.above(2);
                  if (level.isLoaded(spawnPos) && level.isLoaded(headPos) && isSpawnSpaceClear(level, spawnPos) && isSpawnSpaceClear(level, headPos)) {
                     return base;
                  }
               }
            }
         }
      }

      return null;
   }

   private static boolean isSpawnSpaceClear(ServerLevel level, BlockPos pos) {
      BlockState s = level.getBlockState(pos);
      VoxelShape shape = s.getCollisionShape(level, pos);
      return shape.isEmpty() && s.getFluidState().isEmpty();
   }

   private static void spawnProtectorAt(ServerLevel level, BlockPos dullsoilBase, RandomSource random) {
      Entity e = ((EntityType)ThedullingModEntities.PROTECTOR.get()).create(level);
      if (e != null) {
         double sx = (double)dullsoilBase.getX() + 0.5;
         double sy = (double)dullsoilBase.getY() + 1.0;
         double sz = (double)dullsoilBase.getZ() + 0.5;
         e.moveTo(sx, sy, sz, random.nextFloat() * 360.0F, 0.0F);
         if (e instanceof Mob mob) {
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(dullsoilBase), MobSpawnType.TRIGGERED, null, null);
         }

         level.addFreshEntity(e);
      }
   }
}
