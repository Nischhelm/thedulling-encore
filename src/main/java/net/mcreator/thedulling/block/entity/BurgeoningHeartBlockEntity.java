package net.mcreator.thedulling.block.entity;

import net.mcreator.thedulling.ThedullingModBlockEntities;
import net.mcreator.thedulling.entity.BurgeoningEntity;
import net.mcreator.thedulling.entity.BurgeoningSporeEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.world.BurgeoningPopulationData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class BurgeoningHeartBlockEntity extends BlockEntity {
   private static final int MIN_SPORE_COOLDOWN = 200;
   private static final int MAX_SPORE_COOLDOWN = 1800;
   private static final int MAX_BURGEONING_SPAWNS = 12;
   private int totalBurgeoningSpawns = 0;
   private long scheduledDay = Long.MIN_VALUE;
   private int dailySpawnTime = -1;
   private boolean dailySpawnPending = false;
   private int mobRetryCooldown = 0;
   private int sporeCooldown = -1;
   private int reservedBurgeoningSpawns = 0;
   private int reserveRetryCooldown = 0;

   public BurgeoningHeartBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ThedullingModBlockEntities.BURGEONING_HEART.get(), pos, state);
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, BurgeoningHeartBlockEntity be) {
      if (level instanceof ServerLevel serverLevel) {
         if (be.totalBurgeoningSpawns >= 12) {
            be.dieIntoBirchLog(serverLevel, pos);
         } else {
            long currentDay = serverLevel.getDayTime() / 24000L;
            if (be.scheduledDay != currentDay) {
               be.scheduledDay = currentDay;
               be.dailySpawnPending = be.totalBurgeoningSpawns < 12;
               be.dailySpawnTime = be.rollDailySpawnTime(serverLevel);
               be.mobRetryCooldown = 0;
               if (be.sporeCooldown < 0) {
                  be.sporeCooldown = be.rollSporeCooldown(serverLevel);
               }

               be.setChanged();
            }

            if (be.isActiveDay(serverLevel)) {
               BurgeoningPopulationData population = BurgeoningPopulationData.get(serverLevel);
               if (be.sporeCooldown < 0) {
                  be.sporeCooldown = be.rollSporeCooldown(serverLevel);
                  be.setChanged();
               } else if (be.sporeCooldown > 0) {
                  be.sporeCooldown--;
               } else {
                  be.spawnSpore(serverLevel, pos);
                  be.sporeCooldown = be.rollSporeCooldown(serverLevel);
                  be.setChanged();
               }

               if (be.reservedBurgeoningSpawns > 0 && be.totalBurgeoningSpawns < 12 && population.canSpawnMore()) {
                  if (be.reserveRetryCooldown > 0) {
                     be.reserveRetryCooldown--;
                  } else if (be.spawnBurgeoning(serverLevel, pos)) {
                     be.reservedBurgeoningSpawns--;
                     be.totalBurgeoningSpawns++;
                     be.reserveRetryCooldown = 0;
                     be.setChanged();
                     if (be.totalBurgeoningSpawns >= 12) {
                        be.dieIntoBirchLog(serverLevel, pos);
                        return;
                     }
                  } else {
                     be.reserveRetryCooldown = 20;
                  }
               }

               long timeOfDay = serverLevel.getDayTime() % 24000L;
               if (be.dailySpawnPending && timeOfDay >= (long)be.dailySpawnTime) {
                  if (!population.canSpawnMore()) {
                     be.reservedBurgeoningSpawns++;
                     be.dailySpawnPending = false;
                     be.mobRetryCooldown = 0;
                     be.setChanged();
                     return;
                  }

                  if (be.mobRetryCooldown > 0) {
                     be.mobRetryCooldown--;
                  } else if (be.spawnBurgeoning(serverLevel, pos)) {
                     be.totalBurgeoningSpawns++;
                     be.dailySpawnPending = false;
                     be.mobRetryCooldown = 0;
                     be.setChanged();
                     if (be.totalBurgeoningSpawns >= 12) {
                        be.dieIntoBirchLog(serverLevel, pos);
                     }
                  } else {
                     be.mobRetryCooldown = 20;
                  }
               }
            }
         }
      }
   }

   private boolean isActiveDay(ServerLevel level) {
      return level.dimension().equals(Level.OVERWORLD) && level.isDay();
   }

   private int rollDailySpawnTime(ServerLevel level) {
      int now = (int)(level.getDayTime() % 24000L);
      if (this.isActiveDay(level) && now < 12000) {
         int min = Math.max(1, now);
         int max = 11999;
         return min >= max ? max : Mth.nextInt(level.random, min, max);
      } else {
         return Mth.nextInt(level.random, 1, 11999);
      }
   }

   private int rollSporeCooldown(ServerLevel level) {
      return Mth.nextInt(level.random, 200, 1800);
   }

   private boolean spawnBurgeoning(ServerLevel level, BlockPos heartPos) {
      for (int i = 0; i < 40; i++) {
         int dx = Mth.nextInt(level.random, -8, 8);
         int dz = Mth.nextInt(level.random, -8, 8);
         int dy = Mth.nextInt(level.random, -4, 4);
         BlockPos groundPos = heartPos.offset(dx, dy, dz);
         if (this.canSpawnBurgeoningAt(level, groundPos)) {
            BurgeoningEntity mob = new BurgeoningEntity((EntityType<BurgeoningEntity>)ThedullingModEntities.BURGEONING.get(), level);
            double x = (double)groundPos.getX() + 0.5;
            double y = (double)groundPos.getY() + 1.0;
            double z = (double)groundPos.getZ() + 0.5;
            mob.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
            if (level.noCollision(mob) && level.addFreshEntity(mob)) {
               BurgeoningPopulationData.get(level).registerBurgeoning(mob);
               return true;
            }
         }
      }

      return false;
   }

   private boolean canSpawnBurgeoningAt(ServerLevel level, BlockPos groundPos) {
      BlockState ground = level.getBlockState(groundPos);
      if (!ground.isFaceSturdy(level, groundPos, Direction.UP)) {
         return false;
      } else {
         for (int i = 1; i <= 3; i++) {
            BlockPos checkPos = groundPos.above(i);
            BlockState checkState = level.getBlockState(checkPos);
            if (!checkState.getFluidState().isEmpty()) {
               return false;
            }

            if (!checkState.isAir() && !checkState.getCollisionShape(level, checkPos).isEmpty()) {
               return false;
            }
         }

         return true;
      }
   }

   private void spawnSpore(ServerLevel level, BlockPos pos) {
      BurgeoningSporeEntity spore = new BurgeoningSporeEntity((EntityType<BurgeoningSporeEntity>)ThedullingModEntities.BURGEONING_SPORE.get(), level);
      double x = (double)pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 0.8;
      double y = (double)pos.getY() + 0.9 + level.random.nextDouble() * 0.5;
      double z = (double)pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.8;
      spore.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
      spore.setDeltaMovement((level.random.nextDouble() - 0.5) * 0.08, 0.03 + level.random.nextDouble() * 0.04, (level.random.nextDouble() - 0.5) * 0.08);
      level.addFreshEntity(spore);
   }

   private void dieIntoBirchLog(ServerLevel level, BlockPos pos) {
      level.setBlock(pos, Blocks.BIRCH_LOG.defaultBlockState(), 3);
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putInt("TotalBurgeoningSpawns", this.totalBurgeoningSpawns);
      tag.putLong("ScheduledDay", this.scheduledDay);
      tag.putInt("DailySpawnTime", this.dailySpawnTime);
      tag.putBoolean("DailySpawnPending", this.dailySpawnPending);
      tag.putInt("MobRetryCooldown", this.mobRetryCooldown);
      tag.putInt("SporeCooldown", this.sporeCooldown);
      tag.putInt("ReservedBurgeoningSpawns", this.reservedBurgeoningSpawns);
      tag.putInt("ReserveRetryCooldown", this.reserveRetryCooldown);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.totalBurgeoningSpawns = tag.getInt("TotalBurgeoningSpawns");
      this.scheduledDay = tag.getLong("ScheduledDay");
      this.dailySpawnTime = tag.getInt("DailySpawnTime");
      this.dailySpawnPending = tag.getBoolean("DailySpawnPending");
      this.mobRetryCooldown = tag.getInt("MobRetryCooldown");
      this.sporeCooldown = tag.getInt("SporeCooldown");
      this.reservedBurgeoningSpawns = tag.getInt("ReservedBurgeoningSpawns");
      this.reserveRetryCooldown = tag.getInt("ReserveRetryCooldown");
   }
}
