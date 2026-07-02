package net.mcreator.thedulling;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import net.mcreator.thedulling.entity.SculkDiscipleEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SculkDiscipleSonicBeamGoal extends Goal {
   private final SculkDiscipleEntity mob;
   private boolean fired = false;
   private boolean telegraphSoundPlayed = false;
   private static final double BEAM_RANGE = 15.0;
   private static final int AIM_LOCK_TICKS = 10;
   private static final double BLOCK_BREAK_RADIUS = 1.35;
   private static final double BLOCK_BREAK_STEP = 0.35;
   private static final int ENRAGED_SECOND_BEAM_DELAY_TICKS = 10;
   private Vec3 lockedAimPos = null;
   private boolean aimLocked = false;
   private boolean secondBeamPending = false;
   private int secondBeamTicks = 0;
   private Vec3 secondLockedAimPos = null;

   public SculkDiscipleSonicBeamGoal(SculkDiscipleEntity mob) {
      this.mob = mob;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public boolean canUse() {
      LivingEntity target = this.mob.getTarget();
      if (target != null && target.isAlive()) {
         int cd = this.mob.getSonicCooldownTicks();
         return cd >= 0 && cd <= SculkDiscipleEntity.getSonicTelegraphTicks();
      } else {
         return false;
      }
   }

   public boolean canContinueToUse() {
      LivingEntity target = this.mob.getTarget();
      if (target == null || !target.isAlive()) {
         return false;
      } else if (this.secondBeamPending) {
         return true;
      } else {
         int cd = this.mob.getSonicCooldownTicks();
         return cd >= 0 && cd <= SculkDiscipleEntity.getSonicTelegraphTicks();
      }
   }

   public void start() {
      this.fired = false;
      this.aimLocked = false;
      this.lockedAimPos = null;
      this.telegraphSoundPlayed = false;
      this.secondBeamPending = false;
      this.secondBeamTicks = 0;
      this.secondLockedAimPos = null;
      this.mob.getNavigation().stop();
   }

   public void stop() {
      this.fired = false;
      this.aimLocked = false;
      this.lockedAimPos = null;
      this.telegraphSoundPlayed = false;
      this.secondBeamPending = false;
      this.secondBeamTicks = 0;
      this.secondLockedAimPos = null;
   }

   public void tick() {
      LivingEntity target = this.mob.getTarget();
      if (target == null || !target.isAlive()) {
         this.cancelAndResetCooldown();
      } else if (this.secondBeamPending) {
         this.tickSecondBeam(target);
      } else {
         int cd = this.mob.getSonicCooldownTicks();
         Level level = this.mob.level();
         if (!level.isClientSide && !this.telegraphSoundPlayed && cd == SculkDiscipleEntity.getSonicTelegraphTicks()) {
            this.telegraphSoundPlayed = true;
            level.playSound(null, this.mob.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 2.0F, 0.5F);
         }

         if (!this.aimLocked && cd == 10) {
            this.lockedAimPos = target.getEyePosition();
            this.aimLocked = true;
         }

         Vec3 lookPos = this.aimLocked && this.lockedAimPos != null ? this.lockedAimPos : target.getEyePosition();
         this.mob.getLookControl().setLookAt(lookPos.x, lookPos.y, lookPos.z, 30.0F, 30.0F);
         this.mob.getNavigation().stop();
         if (cd > 0) {
            this.spawnEyeTelegraph();
         } else {
            if (!this.fired && cd == 0) {
               this.fired = true;
               Vec3 aimPos = this.lockedAimPos != null ? this.lockedAimPos : target.getEyePosition();
               this.doSonicBeam(aimPos);
               if (EnragementManager.isEnraged(this.mob)) {
                  this.beginSecondBeamAim(target);
               } else {
                  this.mob.resetSonicCooldown();
               }
            }
         }
      }
   }

   private void beginSecondBeamAim(LivingEntity target) {
      this.secondBeamPending = true;
      this.secondBeamTicks = 10;
      this.secondLockedAimPos = target.getEyePosition();
      this.aimLocked = false;
      this.lockedAimPos = null;
      this.mob.getNavigation().stop();
      Level level = this.mob.level();
      if (!level.isClientSide) {
         level.playSound(null, this.mob.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 2.0F, 0.45F);
      }
   }

   private void tickSecondBeam(LivingEntity target) {
      if (this.secondLockedAimPos == null) {
         this.secondLockedAimPos = target.getEyePosition();
      }

      this.mob.getLookControl().setLookAt(this.secondLockedAimPos.x, this.secondLockedAimPos.y, this.secondLockedAimPos.z, 30.0F, 30.0F);
      this.mob.getNavigation().stop();
      this.spawnEyeTelegraph();
      this.secondBeamTicks--;
      if (this.secondBeamTicks <= 0) {
         this.doSonicBeam(this.secondLockedAimPos);
         this.secondBeamPending = false;
         this.secondBeamTicks = 0;
         this.secondLockedAimPos = null;
         this.mob.resetSonicCooldown();
      }
   }

   private void cancelAndResetCooldown() {
      this.secondBeamPending = false;
      this.secondBeamTicks = 0;
      this.secondLockedAimPos = null;
      this.fired = false;
      this.aimLocked = false;
      this.lockedAimPos = null;
      this.telegraphSoundPlayed = false;
      this.mob.resetSonicCooldown();
   }

   private void spawnEyeTelegraph() {
      if (this.mob.level() instanceof ServerLevel serverLevel) {
         double var8 = this.mob.getX();
         double y = this.mob.getY() + (double)this.mob.getBbHeight() + 0.6;
         double z = this.mob.getZ();
         serverLevel.sendParticles((SimpleParticleType)ThedullingModParticleTypes.EYE.get(), var8, y, z, 3, 0.25, 0.2, 0.25, 0.01);
      }
   }

   private void doSonicBeam(Vec3 aimPos) {
      Level level = this.mob.level();
      level.playSound(null, this.mob.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2.0F, 1.0F);
      Vec3 start = this.mob.getEyePosition();
      Vec3 delta = aimPos.subtract(start);
      double deltaLength = delta.length();
      if (!(deltaLength < 0.001)) {
         Vec3 dir = delta.normalize();
         double len = 15.0;
         if (!level.isClientSide && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            this.breakBlocksAlongRay((ServerLevel)level, start, dir, len);
         }

         if (!level.isClientSide) {
            this.spawnBeamParticles((ServerLevel)level, start, dir, len);
            this.damageLivingAlongRay(level, start, dir, len);
         }
      }
   }

   private boolean isDullAlly(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else {
         if (entity instanceof Mob mobEntity && VeilMindControl.isVeiled(mobEntity)) {
            return true;
         }

         return entity.getAttributes() != null
               && ThedullingModAttributes.DULL != null
               && ThedullingModAttributes.DULL.get() != null
               && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
            : false;
      }
   }

   private void damageLivingAlongRay(Level level, Vec3 start, Vec3 dir, double len) {
      double radius = 0.75;
      float damage = 10.0F;
      Vec3 end = start.add(dir.scale(len));
      AABB sweep = new AABB(start, end).inflate(0.75);

      for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, sweep, ent -> ent.isAlive() && ent != this.mob)) {
         if (!this.isDullAlly(entity)) {
            Vec3 center = entity.getBoundingBox().getCenter();
            Vec3 closest = closestPointOnSegment(start, end, center);
            if (entity.getBoundingBox().inflate(0.75).contains(closest)) {
               entity.hurt(level.damageSources().sonicBoom(this.mob), 10.0F);
               Vec3 knockback = dir.scale(1.5);
               entity.push(knockback.x, 0.1, knockback.z);
            }
         }
      }
   }

   private static Vec3 closestPointOnSegment(Vec3 a, Vec3 b, Vec3 p) {
      Vec3 ab = b.subtract(a);
      double abLenSqr = ab.lengthSqr();
      if (abLenSqr < 1.0E-7) {
         return a;
      } else {
         double t = p.subtract(a).dot(ab) / abLenSqr;
         t = Mth.clamp(t, 0.0, 1.0);
         return a.add(ab.scale(t));
      }
   }

   private void breakBlocksAlongRay(ServerLevel level, Vec3 start, Vec3 dir, double len) {
      int steps = Mth.clamp((int)Math.ceil(len / 0.35), 1, 240);
      Vec3 end = start.add(dir.scale(len));
      Vec3 step = dir.scale(len / (double)steps);
      Vec3 point = start;
      Set<BlockPos> visited = new HashSet<>();
      int radiusCeil = Mth.ceil(1.35);

      for (int i = 0; i <= steps; i++) {
         BlockPos center = BlockPos.containing(point);
         point = point.add(step);

         for (int ox = -radiusCeil; ox <= radiusCeil; ox++) {
            for (int oy = -radiusCeil; oy <= radiusCeil; oy++) {
               for (int oz = -radiusCeil; oz <= radiusCeil; oz++) {
                  BlockPos pos = center.offset(ox, oy, oz);
                  if (visited.add(pos) && level.isLoaded(pos)) {
                     Vec3 blockCenter = Vec3.atCenterOf(pos);
                     Vec3 closest = closestPointOnSegment(start, end, blockCenter);
                     if (!(blockCenter.distanceToSqr(closest) > 1.8225000000000002)) {
                        this.tryBreakBeamBlock(level, pos);
                     }
                  }
               }
            }
         }
      }
   }

   private void tryBreakBeamBlock(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (!state.isAir()) {
         if (state.getFluidState().isEmpty()) {
            if (!(state.getDestroySpeed(level, pos) < 0.0F)) {
               if (!state.is(BlockTags.WITHER_IMMUNE)) {
                  if (level.getBlockEntity(pos) == null && !state.hasBlockEntity()) {
                     level.destroyBlock(pos, false);
                  }
               }
            }
         }
      }
   }

   private void spawnBeamParticles(ServerLevel level, Vec3 start, Vec3 dir, double len) {
      int steps = Mth.clamp((int)Math.ceil(len / 1.0), 1, 80);
      Vec3 step = dir.scale(len / (double)steps);
      Vec3 point = start;

      for (int i = 0; i <= steps; i++) {
         level.sendParticles(ParticleTypes.SONIC_BOOM, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0);
         point = point.add(step);
      }
   }
}
