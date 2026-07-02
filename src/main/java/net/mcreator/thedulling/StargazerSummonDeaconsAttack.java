package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.DeaconEntity;
import net.mcreator.thedulling.entity.StargazerAnchoriteEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

public class StargazerSummonDeaconsAttack implements StargazerAnchoriteAttack {
   public static final int ID = 4;
   private static final int DURATION_TICKS = 20;
   private int spawned = 0;

   @Override
   public int getAttackId() {
      return 4;
   }

   @Override
   public int getDurationTicks() {
      return 20;
   }

   @Override
   public boolean canStart(StargazerAnchoriteEntity mob, LivingEntity target) {
      if (mob.level() instanceof ServerLevel level) {
         AABB var5 = mob.getBoundingBox().inflate(16.0);
         return level.getEntitiesOfClass(DeaconEntity.class, var5, deacon -> deacon != null && deacon.isAlive()).isEmpty();
      } else {
         return false;
      }
   }

   @Override
   public void start(StargazerAnchoriteEntity mob, LivingEntity target) {
      this.spawned = 0;
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      this.playGrowl(mob);
      this.spawnOneDeacon(mob, target);
   }

   @Override
   public void tick(StargazerAnchoriteEntity mob, LivingEntity target, int attackTick) {
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      if (target != null && target.isAlive()) {
         mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
      }

      if (attackTick == 10 && this.spawned < 2) {
         this.spawnOneDeacon(mob, target);
      }
   }

   @Override
   public void stop(StargazerAnchoriteEntity mob) {
      mob.getNavigation().stop();
      mob.resetStargazerIdleAnimation();
   }

   private void playGrowl(StargazerAnchoriteEntity mob) {
      if (mob.level() instanceof ServerLevel level) {
         SoundEvent growl = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "hoardergrowl"));
         if (growl != null) {
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), growl, SoundSource.HOSTILE, 1.6F, 0.92F + mob.getRandom().nextFloat() * 0.16F);
         }
      }
   }

   private void spawnOneDeacon(StargazerAnchoriteEntity mob, LivingEntity target) {
      if (mob.level() instanceof ServerLevel level) {
         BlockPos spawnPos = findStandablePosNear(level, mob);
         if (spawnPos != null) {
            Mob deacon = (Mob)((EntityType)ThedullingModEntities.DEACON.get()).create(level);
            if (deacon != null) {
               double x = (double)spawnPos.getX() + 0.5;
               double y = (double)spawnPos.getY();
               double z = (double)spawnPos.getZ() + 0.5;
               deacon.moveTo(x, y, z, mob.getYRot(), 0.0F);
               deacon.setPersistenceRequired();
               if (target != null && target.isAlive()) {
                  deacon.setTarget(target);
               }

               if (level.noCollision(deacon, deacon.getBoundingBox())) {
                  level.addFreshEntity(deacon);
                  this.spawned++;
                  playSpawnFx(level, mob, x, y, z);
               }
            }
         }
      }
   }

   private static BlockPos findStandablePosNear(ServerLevel level, StargazerAnchoriteEntity mob) {
      BlockPos base = mob.blockPosition();

      for (int attempt = 0; attempt < 32; attempt++) {
         int dx = mob.getRandom().nextInt(5) - 2;
         int dz = mob.getRandom().nextInt(5) - 2;
         if (dx * dx + dz * dz <= 4) {
            BlockPos probe = base.offset(dx, 3, dz);
            BlockPos ground = findGroundBelow(level, probe, 8);
            if (ground != null) {
               BlockPos feet = ground.above();
               BlockPos head = feet.above();
               if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() && level.getBlockState(head).getCollisionShape(level, head).isEmpty()) {
                  return feet;
               }
            }
         }
      }

      return null;
   }

   private static BlockPos findGroundBelow(ServerLevel level, BlockPos start, int range) {
      int minY = Math.max(level.getMinBuildHeight(), start.getY() - range);

      for (int y = start.getY(); y >= minY; y--) {
         BlockPos pos = new BlockPos(start.getX(), y, start.getZ());
         if (!level.hasChunkAt(pos)) {
            return null;
         }

         BlockState state = level.getBlockState(pos);
         if (!state.isAir() && state.getFluidState().isEmpty() && !state.getCollisionShape(level, pos).isEmpty()) {
            return pos;
         }
      }

      return null;
   }

   private static void playSpawnFx(ServerLevel level, StargazerAnchoriteEntity mob, double x, double y, double z) {
      SimpleParticleType particle = null;
      if (ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "effect")) instanceof SimpleParticleType simple) {
         particle = simple;
      }

      if (particle != null) {
         level.sendParticles(particle, x, y + 1.0, z, 45, 0.45, 0.75, 0.45, 0.04);
      }

      level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.7F + mob.getRandom().nextFloat() * 0.1F);
   }
}
