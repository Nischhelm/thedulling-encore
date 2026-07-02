package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.entity.ArcaneEnergyEntity;
import net.mcreator.thedulling.entity.PraefectusEntity;
import net.mcreator.thedulling.entity.ShadowTentacleEntity;
import net.mcreator.thedulling.entity.TorturedSoulEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class PraefectusSpecialController {
   public static final int SA_NONE = 0;
   public static final int SA_TENTACLES_SELF = 1;
   public static final int SA_TENTACLES_TARGET = 2;
   public static final int SA_ARCANE_BARRAGE = 3;
   public static final int SA_BEHIND_TELEPORT = 4;
   public static final int SA_TORTURED_SOUL_FAN = 5;
   private static final int BETWEEN_ATTACKS_TICKS = 80;
   private final PraefectusEntity mob;
   private int cooldown = 0;
   private int lastAttack = 0;
   private final int[] pool = new int[]{1, 2, 3, 4, 5};
   private int activeType = 0;
   private int activeElapsed = 0;
   private boolean didStart = false;
   private int teleportTick = -1;

   public PraefectusSpecialController(PraefectusEntity mob) {
      this.mob = mob;
   }

   private static <T> void shuffleWithRandomSource(List<T> list, RandomSource rand) {
      for (int i = list.size() - 1; i > 0; i--) {
         int j = rand.nextInt(i + 1);
         T tmp = list.get(i);
         list.set(i, list.get(j));
         list.set(j, tmp);
      }
   }

   public void tickServer() {
      if (!this.mob.level().isClientSide) {
         LivingEntity target = this.mob.getTarget();
         boolean hostile = target != null && target.isAlive();
         if (!hostile) {
            if (this.mob.isSpecialActive()) {
               this.mob.endSpecial(this.mob.getSpecialType());
            }

            this.cooldown = 0;
            this.activeType = 0;
            this.activeElapsed = 0;
            this.didStart = false;
            this.teleportTick = -1;
         } else if (this.mob.isSpecialActive()) {
            int type = this.mob.getSpecialType();
            if (type != this.activeType) {
               this.activeType = type;
               this.activeElapsed = 0;
               this.didStart = false;
               this.teleportTick = -1;
            }

            this.activeElapsed++;
            int remain = this.mob.getSpecialRemain();
            if (remain > 0) {
               this.mob.setSpecialRemain(remain - 1);
            }

            if (!this.didStart) {
               this.didStart = true;
               this.onSpecialStart(type);
            }

            boolean shouldEnd = this.onSpecialTick(type, this.activeElapsed);
            if (!shouldEnd && remain <= 1) {
               shouldEnd = true;
            }

            if (shouldEnd) {
               int ended = this.mob.getSpecialType();
               this.mob.endSpecial(ended);
               this.cooldown = 80;
               this.activeType = 0;
               this.activeElapsed = 0;
               this.didStart = false;
               this.teleportTick = -1;
            }
         } else if (this.cooldown > 0) {
            this.cooldown--;
         } else if (this.pool.length > 0) {
            int next = this.pickNextAttackNoRepeat();
            this.lastAttack = next;
            int duration = this.getDurationTicks(next);
            this.mob.beginSpecial(next, duration);
         }
      }
   }

   private int pickNextAttackNoRepeat() {
      if (this.pool.length == 1) {
         return this.pool[0];
      } else {
         int safety = 0;

         int pick;
         do {
            pick = this.pool[this.mob.getRandom().nextInt(this.pool.length)];
         } while (pick == this.lastAttack && ++safety < 32);

         return pick;
      }
   }

   private int getDurationTicks(int type) {
      if (type == 1) {
         return 40;
      } else if (type == 2) {
         return 40;
      } else if (type == 3) {
         return 70;
      } else if (type == 4) {
         return 80;
      } else {
         return type == 5 ? 40 : 40;
      }
   }

   private void onSpecialStart(int type) {
      if (this.mob.level() instanceof ServerLevel level) {
         switch (type) {
            case 1:
               this.spawnTentaclesAroundSelf(level);
               break;
            case 2:
               this.spawnTentaclesAroundTarget(level);
            case 3:
            default:
               break;
            case 4:
               this.teleportTick = -1;
               break;
            case 5:
               this.fireTorturedSoulFan(level);
         }
      }
   }

   private boolean onSpecialTick(int type, int t) {
      if (this.mob.level() instanceof ServerLevel level) {
         switch (type) {
            case 1:
               return false;
            case 2:
               return false;
            case 3:
               Vec3 cloudPos = this.getEyeCloudPos();
               if (t <= 20) {
                  this.spawnEyeCloud(level, cloudPos);
               }

               if (t == 20) {
                  this.spawnArcaneEnergy(level, cloudPos);
               }

               if (t >= 30 && t < 50) {
                  this.spawnEyeCloud(level, cloudPos);
               }

               if (t == 50) {
                  this.spawnArcaneEnergy(level, cloudPos);
               }

               return t >= 70;
            case 4:
               LivingEntity target = this.mob.getTarget();
               if (target != null && target.isAlive()) {
                  if (this.teleportTick < 0) {
                     boolean success = this.tryTeleportBehindTarget(level, target);
                     if (success) {
                        this.teleportTick = t;
                        return false;
                     }

                     return t >= 40;
                  }

                  return t >= this.teleportTick + 40;
               }

               return true;
            case 5:
               return false;
            default:
               return true;
         }
      } else {
         return true;
      }
   }

   private void spawnTentaclesAroundSelf(ServerLevel level) {
      BlockPos center = this.mob.blockPosition();
      List<BlockPos> spots = this.findStandableSpots(level, center, 3, 2);
      shuffleWithRandomSource(spots, this.mob.getRandom());
      int count = Math.min(6, spots.size());

      for (int i = 0; i < count; i++) {
         this.spawnShadowTentacle(level, spots.get(i));
      }
   }

   private void spawnTentaclesAroundTarget(ServerLevel level) {
      LivingEntity target = this.mob.getTarget();
      if (target != null && target.isAlive()) {
         BlockPos center = target.blockPosition();
         List<BlockPos> spots = this.findStandableSpots(level, center, 2, 2);
         spots.removeIf(p -> {
            double px = (double)p.getX() + 0.5;
            double pz = (double)p.getZ() + 0.5;
            double dx = px - target.getX();
            double dz = pz - target.getZ();
            return dx * dx + dz * dz < 1.0;
         });
         shuffleWithRandomSource(spots, this.mob.getRandom());
         int count = Math.min(3, spots.size());

         for (int i = 0; i < count; i++) {
            this.spawnShadowTentacle(level, spots.get(i));
         }
      }
   }

   private void spawnShadowTentacle(ServerLevel level, BlockPos pos) {
      level.sendParticles(ParticleTypes.SQUID_INK, (double)pos.getX() + 0.5, (double)pos.getY() + 0.2, (double)pos.getZ() + 0.5, 12, 0.25, 0.15, 0.25, 0.02);
      level.playSound(
         null,
         (double)pos.getX() + 0.5,
         (double)pos.getY() + 0.5,
         (double)pos.getZ() + 0.5,
         SoundEvents.EVOKER_CAST_SPELL,
         SoundSource.HOSTILE,
         0.55F,
         0.4F + this.mob.getRandom().nextFloat() * 0.2F
      );
      EntityType<ShadowTentacleEntity> type = (EntityType<ShadowTentacleEntity>)ThedullingModEntities.SHADOW_TENTACLE.get();
      ShadowTentacleEntity e = (ShadowTentacleEntity)type.create(level);
      if (e != null) {
         e.moveTo((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, this.mob.getYRot(), 0.0F);
         level.addFreshEntity(e);
      }
   }

   private Vec3 getEyeCloudPos() {
      return new Vec3(this.mob.getX(), this.mob.getY() + (double)this.mob.getBbHeight() + 0.35, this.mob.getZ());
   }

   private void spawnEyeCloud(ServerLevel level, Vec3 pos) {
      level.sendParticles((SimpleParticleType)ThedullingModParticleTypes.EYE.get(), pos.x, pos.y, pos.z, 5, 0.35, 0.18, 0.35, 0.0);
   }

   private void spawnArcaneEnergy(ServerLevel level, Vec3 spawnPos) {
      LivingEntity target = this.mob.getTarget();
      if (target != null && target.isAlive()) {
         Vec3 to = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         Vec3 dir = to.subtract(spawnPos);
         if (dir.lengthSqr() < 1.0E-6) {
            dir = new Vec3(0.0, 0.0, 1.0);
         } else {
            dir = dir.normalize();
         }

         Vec3 initialVel = dir.scale(0.55);
         ArcaneEnergyEntity ae = new ArcaneEnergyEntity((EntityType<? extends ArcaneEnergyEntity>)ThedullingModEntities.ARCANE_ENERGY.get(), level);
         ae.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, this.mob.getYRot(), this.mob.getXRot());
         ae.initFromShooter(this.mob, target, initialVel);
         level.addFreshEntity(ae);
      }
   }

   private boolean tryTeleportBehindTarget(ServerLevel level, LivingEntity target) {
      Vec3 look = target.getLookAngle();
      Vec3 horiz = new Vec3(look.x, 0.0, look.z);
      if (horiz.lengthSqr() < 1.0E-6) {
         float yRot = target.getYRot();
         horiz = new Vec3((double)(-Mth.sin(yRot * (float) (Math.PI / 180.0))), 0.0, (double)Mth.cos(yRot * (float) (Math.PI / 180.0)));
      } else {
         horiz = horiz.normalize();
      }

      Vec3 behindDir = horiz.scale(-1.0);
      double dist = (double)target.getBbWidth() * 0.5 + (double)this.mob.getBbWidth() * 0.5 + 0.05;
      Vec3 base = target.position().add(behindDir.scale(dist));
      BlockPos basePos = BlockPos.containing(base.x, target.getY(), base.z);

      for (int yOff = 2; yOff >= -2; yOff--) {
         BlockPos p = basePos.offset(0, yOff, 0);
         Vec3 tp = this.standableTeleportPos(level, p);
         if (tp != null) {
            this.doSmokeTeleport(level, tp, target.getYRot());
            return true;
         }
      }

      return false;
   }

   private Vec3 standableTeleportPos(ServerLevel level, BlockPos pos) {
      if (!this.isStandableBlock(level, pos)) {
         return null;
      } else {
         double x = (double)pos.getX() + 0.5;
         double y = (double)pos.getY();
         double z = (double)pos.getZ() + 0.5;
         AABB moved = this.mob.getBoundingBox().move(x - this.mob.getX(), y - this.mob.getY(), z - this.mob.getZ());
         if (!level.noCollision(this.mob, moved)) {
            return null;
         } else {
            return !level.getWorldBorder().isWithinBounds(pos) ? null : new Vec3(x, y, z);
         }
      }
   }

   private void doSmokeTeleport(ServerLevel level, Vec3 tp, float faceYaw) {
      level.sendParticles(ParticleTypes.SQUID_INK, this.mob.getX(), this.mob.getY() + 0.2, this.mob.getZ(), 18, 0.35, 0.25, 0.35, 0.02);
      this.mob.teleportTo(tp.x, tp.y, tp.z);
      this.mob.getNavigation().stop();
      this.mob.setDeltaMovement(0.0, this.mob.getDeltaMovement().y, 0.0);
      this.mob.setYRot(faceYaw);
      this.mob.yBodyRot = faceYaw;
      this.mob.yHeadRot = faceYaw;
      level.sendParticles(ParticleTypes.SQUID_INK, tp.x, tp.y + 0.2, tp.z, 18, 0.35, 0.25, 0.35, 0.02);
   }

   private void fireTorturedSoulFan(ServerLevel level) {
      LivingEntity target = this.mob.getTarget();
      if (target != null && target.isAlive()) {
         Vec3 spawn = new Vec3(this.mob.getX(), this.mob.getY() + (double)this.mob.getBbHeight() * 0.75, this.mob.getZ());
         Vec3 aim = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         Vec3 baseDir = aim.subtract(spawn);
         if (baseDir.lengthSqr() < 1.0E-6) {
            baseDir = new Vec3(0.0, 0.0, 1.0);
         }

         baseDir = baseDir.normalize();
         float speed = 0.35F;
         float inaccuracy = 0.0F;
         double[] angles = new double[]{-10.0, 0.0, 10.0};

         for (double deg : angles) {
            Vec3 dir = rotateY(baseDir, deg);
            TorturedSoulEntity bolt = new TorturedSoulEntity(
               (EntityType<? extends TorturedSoulEntity>)ThedullingModEntities.TORTURED_SOUL.get(), this.mob, level
            );
            bolt.moveTo(spawn.x, spawn.y, spawn.z, this.mob.getYRot(), this.mob.getXRot());
            bolt.shoot(dir.x, dir.y, dir.z, 0.35F, 0.0F);
            bolt.setSilent(true);
            level.addFreshEntity(bolt);
         }
      }
   }

   private static Vec3 rotateY(Vec3 v, double degrees) {
      double rad = degrees * (float) (Math.PI / 180.0);
      double cos = Math.cos(rad);
      double sin = Math.sin(rad);
      double x = v.x * cos - v.z * sin;
      double z = v.x * sin + v.z * cos;
      return new Vec3(x, v.y, z);
   }

   private List<BlockPos> findStandableSpots(ServerLevel level, BlockPos center, int radius, int yScan) {
      List<BlockPos> out = new ArrayList<>();
      int rSq = radius * radius;

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dz = -radius; dz <= radius; dz++) {
            if (dx * dx + dz * dz <= rSq) {
               for (int dy = yScan; dy >= -yScan; dy--) {
                  BlockPos p = center.offset(dx, dy, dz);
                  if (this.isStandableBlock(level, p)) {
                     out.add(p);
                     break;
                  }
               }
            }
         }
      }

      return out;
   }

   private boolean isStandableBlock(ServerLevel level, BlockPos pos) {
      if (pos.getY() <= level.getMinBuildHeight() + 1) {
         return false;
      } else if (pos.getY() >= level.getMaxBuildHeight() - 2) {
         return false;
      } else {
         BlockPos below = pos.below();
         BlockState floor = level.getBlockState(below);
         if (!floor.isFaceSturdy(level, below, Direction.UP)) {
            return false;
         } else if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            return false;
         } else if (!level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
            return false;
         } else {
            return !level.getFluidState(pos).isEmpty() ? false : level.getFluidState(pos.above()).isEmpty();
         }
      }
   }
}
