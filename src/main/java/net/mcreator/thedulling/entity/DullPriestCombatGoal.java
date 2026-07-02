package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.List;
import net.mcreator.thedulling.CrossBeamManager;
import net.mcreator.thedulling.DeathstormManager;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.LaserWallManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class DullPriestCombatGoal extends Goal {
   private final DullPriestEntity priest;
   private final List<DullPriestAttack> attacks;
   private DullPriestAttack currentAttack;
   private int currentAttackTick = 0;
   private int attackCooldown = 0;
   private int lastAttackIndex = -1;
   private double currentOrbitRadius = 6.0;
   private double desiredOrbitRadius = 6.0;
   private double currentOrbitYOffsetRange = 1.0;
   private double desiredOrbitYOffsetRange = 1.0;
   private double orbitAngle = 0.0;
   private double orbitDirection = 1.0;
   private double verticalPhase = 0.0;
   private static final int NORMAL_ATTACK_COOLDOWN = 20;
   private static final int ENRAGED_ATTACK_COOLDOWN = 12;
   private static final double ENRAGED_ORBIT_SPEED_MULTIPLIER = 1.25;
   private static final double NORMAL_MAX_ORBIT_SPEED = 0.42;
   private static final double ENRAGED_MAX_ORBIT_SPEED = 0.5;

   public DullPriestCombatGoal(DullPriestEntity priest) {
      this.priest = priest;
      this.attacks = List.of(new DullPriestLaserWallAttack(), new DullPriestCrossBeamAttack(), new DullPriestDeathstormAttack());
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   private void updateFacingTarget(LivingEntity target) {
      Vec3 from = this.priest.getEyePosition();
      Vec3 to = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
      Vec3 diff = to.subtract(from);
      double flat = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
      float yaw = (float)(Mth.atan2(diff.z, diff.x) * (180.0 / Math.PI)) - 90.0F;
      float pitch = (float)(-(Mth.atan2(diff.y, flat) * (180.0 / Math.PI)));
      pitch = Mth.clamp(pitch, -60.0F, 60.0F);
      this.priest.setYRot(yaw);
      this.priest.yBodyRot = yaw;
      this.priest.yHeadRot = yaw;
      this.priest.yRotO = yaw;
      this.priest.setYHeadRot(yaw);
      this.priest.setXRot(pitch);
      this.priest.xRotO = pitch;
      this.priest.getLookControl().setLookAt(target, 180.0F, 180.0F);
   }

   public boolean canUse() {
      LivingEntity target = this.priest.getTarget();
      return this.isValidTarget(target);
   }

   public boolean canContinueToUse() {
      LivingEntity target = this.priest.getTarget();
      return this.isValidTarget(target);
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public void start() {
      LivingEntity target = this.priest.getTarget();
      if (target != null) {
         Vec3 diff = this.priest.position().subtract(target.position());
         this.orbitAngle = Math.atan2(diff.z, diff.x);
      } else {
         this.orbitAngle = this.priest.getRandom().nextDouble() * (Math.PI * 2);
      }

      this.orbitDirection = this.priest.getRandom().nextBoolean() ? 1.0 : -1.0;
      this.verticalPhase = this.priest.getRandom().nextDouble() * (Math.PI * 2);
      this.currentAttack = null;
      this.currentAttackTick = 0;
      this.attackCooldown = this.getAttackCooldownTicks();
      this.lastAttackIndex = -1;
      this.currentOrbitRadius = 6.0;
      this.desiredOrbitRadius = 6.0;
      this.currentOrbitYOffsetRange = 1.0;
      this.desiredOrbitYOffsetRange = 1.0;
      this.priest.setIdleLoopName("idle");
   }

   public void stop() {
      if (this.currentAttack != null) {
         LivingEntity target = this.priest.getTarget();
         this.currentAttack.onEnd(this.priest, target, this);
      }

      this.currentAttack = null;
      this.currentAttackTick = 0;
      this.attackCooldown = 0;
      this.desiredOrbitRadius = 6.0;
      this.desiredOrbitYOffsetRange = 1.0;
      this.priest.setIdleLoopName("idle");
   }

   public void tick() {
      LivingEntity target = this.priest.getTarget();
      if (this.isValidTarget(target)) {
         this.runAttackBrain(target);
         this.updateOrbitMovement(target);
         this.breakBlocksInPath();
         this.updateFacingTarget(target);
      }
   }

   private void runAttackBrain(LivingEntity target) {
      if (this.currentAttack == null) {
         if (this.attackCooldown > 0) {
            this.attackCooldown--;
            this.desiredOrbitRadius = 6.0;
            this.desiredOrbitYOffsetRange = 1.0;
            this.priest.setIdleLoopName("idle");
            return;
         }

         int nextIndex = this.chooseNextAttackIndex();
         this.lastAttackIndex = nextIndex;
         this.currentAttack = this.attacks.get(nextIndex);
         this.currentAttackTick = 0;
         this.currentAttack.onStart(this.priest, target, this);
      }

      this.currentAttack.tick(this.priest, target, this, this.currentAttackTick);
      this.currentAttackTick++;
      if (this.currentAttackTick >= this.currentAttack.getDurationTicks()) {
         this.currentAttack.onEnd(this.priest, target, this);
         this.currentAttack = null;
         this.currentAttackTick = 0;
         this.attackCooldown = this.getAttackCooldownTicks();
      }
   }

   private int chooseNextAttackIndex() {
      if (this.attacks.size() <= 1) {
         return 0;
      } else {
         int idx = this.priest.getRandom().nextInt(this.attacks.size());
         if (idx == this.lastAttackIndex) {
            idx = (idx + 1 + this.priest.getRandom().nextInt(this.attacks.size() - 1)) % this.attacks.size();
         }

         return idx;
      }
   }

   private void updateOrbitMovement(LivingEntity target) {
      this.currentOrbitRadius = this.currentOrbitRadius + (this.desiredOrbitRadius - this.currentOrbitRadius) * 0.12;
      this.currentOrbitYOffsetRange = this.currentOrbitYOffsetRange + (this.desiredOrbitYOffsetRange - this.currentOrbitYOffsetRange) * 0.12;
      double angularSpeed = 0.065 + 0.01 * Math.sin(((double)this.priest.tickCount + this.verticalPhase) * 0.11);
      if (EnragementManager.isEnraged(this.priest)) {
         angularSpeed *= 1.25;
      }

      this.orbitAngle = this.orbitAngle + this.orbitDirection * angularSpeed;
      double wobbleX = Math.sin((double)this.priest.tickCount * 0.1 + this.verticalPhase) * 0.35;
      double wobbleZ = Math.cos((double)this.priest.tickCount * 0.13 + this.verticalPhase * 1.27) * 0.35;
      double yOffset = Math.sin((double)this.priest.tickCount * 0.08 + this.verticalPhase) * this.currentOrbitYOffsetRange;
      double desiredX = target.getX() + Math.cos(this.orbitAngle) * this.currentOrbitRadius + wobbleX;
      double desiredZ = target.getZ() + Math.sin(this.orbitAngle) * this.currentOrbitRadius + wobbleZ;
      double desiredCenterY = target.getY() + 1.5 + yOffset;
      Vec3 priestCenter = this.priest.position().add(0.0, (double)this.priest.getBbHeight() * 0.5, 0.0);
      Vec3 desiredCenter = new Vec3(desiredX, desiredCenterY, desiredZ);
      Vec3 toDesired = desiredCenter.subtract(priestCenter);
      Vec3 desiredVelocity = toDesired.scale(0.12).add(target.getDeltaMovement().scale(0.3));
      Vec3 currentVelocity = this.priest.getDeltaMovement();
      Vec3 newVelocity = currentVelocity.scale(0.72).add(desiredVelocity.scale(0.28));
      double maxSpeed = EnragementManager.isEnraged(this.priest) ? 0.5 : 0.42;
      if (newVelocity.lengthSqr() > maxSpeed * maxSpeed) {
         newVelocity = newVelocity.normalize().scale(maxSpeed);
      }

      this.priest.setDeltaMovement(newVelocity);
      this.priest.hasImpulse = true;
   }

   private int getAttackCooldownTicks() {
      return EnragementManager.isEnraged(this.priest) ? 12 : 20;
   }

   private void breakBlocksInPath() {
      if (this.priest.level() instanceof ServerLevel serverLevel) {
         Vec3 motion = this.priest.getDeltaMovement();
         if (!(motion.lengthSqr() < 1.0E-4)) {
            AABB sweep = this.priest.getBoundingBox().expandTowards(motion).inflate(0.3);
            int minX = Mth.floor(sweep.minX);
            int minY = Mth.floor(sweep.minY);
            int minZ = Mth.floor(sweep.minZ);
            int maxX = Mth.floor(sweep.maxX);
            int maxY = Mth.floor(sweep.maxY);
            int maxZ = Mth.floor(sweep.maxZ);

            for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
               if (new AABB(pos).intersects(sweep)) {
                  BlockState state = serverLevel.getBlockState(pos);
                  if (this.canSmash(state, serverLevel, pos)) {
                     serverLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                     if (serverLevel.random.nextBoolean()) {
                        serverLevel.sendParticles(
                           ParticleTypes.EXPLOSION, (double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.0
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private boolean canSmash(BlockState state, ServerLevel level, BlockPos pos) {
      if (state.isAir()) {
         return false;
      } else {
         return !state.getFluidState().isEmpty() ? false : !(state.getDestroySpeed(level, pos) < 0.0F);
      }
   }

   private boolean isValidTarget(LivingEntity target) {
      return target != null && target.isAlive();
   }

   public void setDesiredOrbitRadius(double radius) {
      this.desiredOrbitRadius = Math.max(0.5, radius);
   }

   public void setDesiredOrbitYOffsetRange(double range) {
      this.desiredOrbitYOffsetRange = Math.max(0.0, range);
   }

   public void setIdleLoop(String animationName) {
      this.priest.setIdleLoopName(animationName);
   }

   public void castLaserWallAtTarget(int laserCount) {
      if (this.priest.level() instanceof ServerLevel serverLevel) {
         LivingEntity var6 = this.priest.getTarget();
         if (this.isValidTarget(var6)) {
            Vec3 forward = var6.position().subtract(this.priest.position());
            forward = new Vec3(forward.x, 0.0, forward.z);
            if (forward.lengthSqr() < 1.0E-6) {
               forward = new Vec3(0.0, 0.0, 1.0);
            } else {
               forward = forward.normalize();
            }

            Vec3 origin = this.resolveGroundOrigin(serverLevel, this.priest);
            LaserWallManager.start(
               serverLevel,
               origin,
               new LaserWallManager.Settings()
                  .forward(forward)
                  .count(laserCount)
                  .spacing(1.5)
                  .speedPerTick(0.38)
                  .lifetimeTicks(70)
                  .fadeInTicks(5)
                  .riseTicks(10)
                  .beamExtendTicks(5)
                  .fadeOutTicks(5)
                  .riseHeight(3.0)
                  .beamLength(5.0)
                  .sphereRadius(0.65)
                  .beamRadius(0.23)
                  .damage(4.0F)
                  .hitIntervalTicks(2)
                  .owner(this.priest)
            );
         }
      }
   }

   public void castCrossBeamAtTarget() {
      if (this.priest.level() instanceof ServerLevel serverLevel) {
         LivingEntity var4 = this.priest.getTarget();
         if (this.isValidTarget(var4)) {
            Vec3 frozenTargetPoint = var4.position().add(0.0, (double)var4.getBbHeight() * 0.5, 0.0);
            CrossBeamManager.start(
               serverLevel,
               this.priest,
               frozenTargetPoint,
               new CrossBeamManager.Settings()
                  .sphereYOffset(4.0)
                  .sphereRadius(1.0)
                  .beamRange(12.0)
                  .beamRadius(0.25)
                  .fadeInTicks(10)
                  .beamIntroTicks(5)
                  .sweepTicks(30)
                  .fadeOutTicks(5)
                  .explosionPower(6.0F)
            );
         }
      }
   }

   public void castDeathstorm() {
      if (this.priest.level() instanceof ServerLevel serverLevel) {
         DeathstormManager.start(
            serverLevel, this.priest, new DeathstormManager.Settings().radius(2.5).explodeDelayTicks(20).outroTicks(10).projectileSpeed(1.15F)
         );
      }
   }

   private Vec3 resolveGroundOrigin(ServerLevel level, LivingEntity source) {
      int x = Mth.floor(source.getX());
      int z = Mth.floor(source.getZ());
      int startY = Mth.floor(source.getBoundingBox().minY);
      int minY = Math.max(level.getMinBuildHeight(), startY - 48);
      MutableBlockPos pos = new MutableBlockPos(x, startY, z);

      for (int y = startY; y >= minY; y--) {
         pos.set(x, y, z);
         BlockState state = level.getBlockState(pos);
         if (!state.isAir() && state.getFluidState().isEmpty() && !state.getCollisionShape(level, pos).isEmpty()) {
            return new Vec3(source.getX(), (double)y + 1.0, source.getZ());
         }
      }

      return new Vec3(source.getX(), source.getY(), source.getZ());
   }
}
