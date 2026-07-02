package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import net.mcreator.thedulling.entity.DemigodEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

public class DemigodDelayedMeleeGoal extends Goal {
   private final DemigodEntity mob;
   private final double speed;
   private final boolean longMemory;
   private final DemigodDriver driver;
   private final int animTicks;
   private final int hitTick;
   private final int cooldownTicks;
   private int animTick = 0;
   private int cooldown = 0;
   private boolean inAttack = false;
   private boolean didHit = false;
   private static final double SLAM_RADIUS = 16.0;
   private static final double SLAM_RADIUS_SQR = 256.0;
   private static final double SHAKE_RADIUS = 64.0;
   private static final double SHAKE_RADIUS_SQR = 4096.0;
   private static final int SHAKE_TICKS = 40;
   private static final float SHAKE_INTENSITY = 0.95F;
   private static final float START_FACE_DEG = 25.0F;
   private static final float AIM_TURN_DEG_PER_TICK = 6.0F;
   private static final double CONE_COS = Math.cos(Math.toRadians(135.0));
   private float lockedYaw = 0.0F;
   private float lockedPitch = 0.0F;
   private static final int SMASH_MIN_DURATION_TICKS = 30;
   private static final int SMASH_MAX_BLOCKS_PER_TICK = 240;
   private boolean terrainSmashActive = false;
   private int smashR;
   private int smashFootY;
   private int smashHeadY;
   private int smashCenterX;
   private int smashCenterZ;
   private double smashRSqr;
   private double smashMobX;
   private double smashMobZ;
   private double smashForwardX;
   private double smashForwardZ;
   private final ArrayList<DemigodDelayedMeleeGoal.SmashOp> smashOps = new ArrayList<>();
   private int smashOpIndex = 0;
   private int smashOpsPerTick = 1;
   private final MutableBlockPos smashPos = new MutableBlockPos();
   private static final int REPATH_INTERVAL_TICKS = 20;
   private int repathCooldown = 0;
   private static final String K_ATTACK = "dg_attack";
   private static final String K_INTRO_DONE = "dg_intro_done";
   private static final String K_MELEE_ACTIVE = "dg_melee_active";

   private boolean isDirectorBusy() {
      return !this.mob.getPersistentData().getBoolean("dg_intro_done") || this.mob.getPersistentData().getInt("dg_attack") != 0;
   }

   private void setMeleeActive(boolean active) {
      this.mob.getPersistentData().putBoolean("dg_melee_active", active);
   }

   public DemigodDelayedMeleeGoal(DemigodEntity mob, double speed, boolean longMemory, int animTicks, int hitTick, int cooldownTicks) {
      this.mob = mob;
      this.speed = speed;
      this.longMemory = longMemory;
      this.animTicks = Math.max(1, animTicks);
      this.hitTick = Math.max(0, Math.min(hitTick, this.animTicks));
      this.cooldownTicks = Math.max(0, cooldownTicks);
      this.driver = new DemigodDriver(mob);
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public boolean canUse() {
      LivingEntity t = this.mob.getTarget();
      return this.isValidTarget(t) && !this.isDirectorBusy();
   }

   public boolean canContinueToUse() {
      LivingEntity t = this.mob.getTarget();
      if (!this.isValidTarget(t)) {
         return false;
      } else if (this.inAttack) {
         return true;
      } else if (this.isDirectorBusy()) {
         return false;
      } else {
         return !this.longMemory ? !this.mob.getNavigation().isDone() : true;
      }
   }

   public void start() {
      this.animTick = 0;
      this.cooldown = 0;
      this.inAttack = false;
      this.didHit = false;
      this.mob.setAggressive(true);
      this.mob.setSlamLocked(false);
      this.repathCooldown = 0;
      this.terrainSmashActive = false;
      this.smashOps.clear();
      this.smashOpIndex = 0;
      this.smashOpsPerTick = 1;
      this.setMeleeActive(false);
      this.driver.reset();
   }

   public void stop() {
      this.animTick = 0;
      this.inAttack = false;
      this.didHit = false;
      if (!this.isValidTarget(this.mob.getTarget())) {
         this.mob.setAggressive(false);
      }

      this.mob.setSlamLocked(false);
      this.mob.getNavigation().stop();
      this.terrainSmashActive = false;
      this.smashOps.clear();
      this.smashOpIndex = 0;
      this.smashOpsPerTick = 1;
      this.repathCooldown = 0;
      this.setMeleeActive(false);
      this.driver.reset();
   }

   public void tick() {
      LivingEntity target = this.mob.getTarget();
      if (!this.isValidTarget(target)) {
         this.driver.stop();
      } else {
         this.mob.setAggressive(true);
         if (!this.inAttack && this.isDirectorBusy()) {
            this.setMeleeActive(false);
            this.mob.setSlamLocked(false);
            this.mob.getNavigation().stop();
            this.mob.setDeltaMovement(Vec3.ZERO);
            this.driver.stop();
         } else {
            if (this.cooldown > 0) {
               this.cooldown--;
            }

            if (this.inAttack) {
               this.animTick++;
               this.mob.setSlamLocked(true);
               this.mob.getNavigation().stop();
               this.mob.setDeltaMovement(Vec3.ZERO);
               this.driver.stop();
               this.mob.setYRot(this.lockedYaw);
               this.mob.setXRot(this.lockedPitch);
               if (!this.didHit && this.animTick >= this.hitTick) {
                  this.doConeSlam();
                  this.didHit = true;
               }

               if (this.animTick >= this.animTicks) {
                  this.inAttack = false;
                  this.animTick = 0;
                  this.didHit = false;
                  this.cooldown = this.cooldownTicks;
                  this.mob.setSlamLocked(false);
                  this.setMeleeActive(false);
               }

               if (this.mob.level() instanceof ServerLevel sl && this.terrainSmashActive) {
                  this.processTerrainSmash(sl);
               }
            } else {
               double dist2 = this.mob.distanceToSqr(target);
               boolean inRange = dist2 <= 256.0;
               if (this.cooldown == 0 && inRange) {
                  this.mob.getNavigation().stop();
                  this.mob.setDeltaMovement(Vec3.ZERO);
                  this.driver.stop();
                  this.turnTowardTarget(target, 6.0F);
                  if (this.isFacingTarget(target, 25.0F)) {
                     this.beginSlam();
                  }
               } else {
                  this.driver.tickChase(target, this.speed);
                  if (this.mob.level() instanceof ServerLevel sl && this.terrainSmashActive) {
                     this.processTerrainSmash(sl);
                  }
               }
            }
         }
      }
   }

   private void doImpactFX() {
      if (!this.mob.level().isClientSide) {
         this.mob.level().playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0F, 0.5F);
         this.mob
            .level()
            .playSound(
               null,
               this.mob.getX(),
               this.mob.getY(),
               this.mob.getZ(),
               (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "demigodslam")),
               SoundSource.HOSTILE,
               2.0F,
               0.95F + this.mob.getRandom().nextFloat() * 0.1F
            );
         if (this.mob.level() instanceof ServerLevel sl) {
            for (ServerPlayer p : sl.players()) {
               if (p != null && !p.isSpectator() && !p.isCreative()) {
                  double d2 = p.distanceToSqr(this.mob.getX(), this.mob.getY(), this.mob.getZ());
                  if (d2 <= 4096.0) {
                     ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> p), new ScreenShakeS2CPacket(40, 0.95F));
                  }
               }
            }
         }
      }
   }

   private boolean isDullAlly(LivingEntity e) {
      if (e == null) {
         return false;
      } else {
         if (e instanceof Mob m && VeilMindControl.isVeiled(m)) {
            return true;
         }

         if (e.getAttributes() != null
            && ThedullingModAttributes.DULL != null
            && ThedullingModAttributes.DULL.get() != null
            && e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())) {
            AttributeInstance inst = e.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
            return inst != null && inst.getValue() > 0.0;
         } else {
            return false;
         }
      }
   }

   private void doConeSlam() {
      this.doImpactFX();
      float yawRad = (float)Math.toRadians((double)this.lockedYaw);
      Vec3 forward = new Vec3((double)(-Mth.sin(yawRad)), 0.0, (double)Mth.cos(yawRad));
      if (this.mob.level() instanceof ServerLevel sl) {
         this.beginTerrainSmash(sl, this.lockedYaw);
         this.processTerrainSmash(sl);
         ShockwaveManager.start(
            sl,
            new Vec3(this.mob.getX(), this.mob.getY(), this.mob.getZ()),
            new ShockwaveManager.Settings()
               .torusMaxRadius(64.0F)
               .ringThickness(6.0F)
               .torusExpandTicks(100)
               .damage(40.0F)
               .angleDeg(0.0F)
               .outerColor(13631488)
               .rotationDeg(0.0F)
         );
      }

      AABB box = this.mob.getBoundingBox().inflate(16.0, 6.0, 16.0);

      for (LivingEntity e : this.mob.level().getEntitiesOfClass(LivingEntity.class, box, ex -> {
         if (ex == null || !ex.isAlive()) {
            return false;
         } else if (ex == this.mob) {
            return false;
         } else if (this.isDullAlly(ex)) {
            return false;
         } else {
            if (ex instanceof Player p && (p.isSpectator() || p.isCreative())) {
               return false;
            }

            if (this.mob.distanceToSqr(ex) > 256.0) {
               return false;
            } else {
               Vec3 to = ex.position().subtract(this.mob.position());
               Vec3 toXZ = new Vec3(to.x, 0.0, to.z);
               if (toXZ.lengthSqr() < 1.0E-6) {
                  return true;
               } else {
                  Vec3 toDir = toXZ.normalize();
                  double dot = forward.dot(toDir);
                  return dot >= CONE_COS;
               }
            }
         }
      })) {
         this.mob.doHurtTarget(e);
      }
   }

   private double getHardnessLimitForDistSqr(double distSqr) {
      double dist = Math.sqrt(distSqr);
      double frac = dist / 16.0;
      if (frac <= 0.25) {
         return Double.POSITIVE_INFINITY;
      } else if (frac <= 0.5) {
         return 30.0;
      } else {
         return frac <= 0.75 ? 9.0 : 3.5;
      }
   }

   private void beginTerrainSmash(ServerLevel level, float yawDeg) {
      AABB bb = this.mob.getBoundingBox();
      this.smashFootY = Mth.floor(bb.minY) - 1;
      this.smashHeadY = Mth.floor(bb.maxY) + 1;
      BlockPos center = this.mob.blockPosition();
      this.smashCenterX = center.getX();
      this.smashCenterZ = center.getZ();
      this.smashR = (int)Math.ceil(16.0);
      this.smashRSqr = 256.0;
      this.smashMobX = this.mob.getX();
      this.smashMobZ = this.mob.getZ();
      float yawRad = (float)Math.toRadians((double)yawDeg);
      this.smashForwardX = (double)(-Mth.sin(yawRad));
      this.smashForwardZ = (double)Mth.cos(yawRad);
      this.smashOps.clear();
      this.smashOpIndex = 0;

      for (int dx = -this.smashR; dx <= this.smashR; dx++) {
         for (int dz = -this.smashR; dz <= this.smashR; dz++) {
            double d2 = (double)dx * (double)dx + (double)dz * (double)dz;
            if (!(d2 > this.smashRSqr)) {
               double bx = (double)(this.smashCenterX + dx) + 0.5;
               double bz = (double)(this.smashCenterZ + dz) + 0.5;
               double vx = bx - this.smashMobX;
               double vz = bz - this.smashMobZ;
               double len2 = vx * vx + vz * vz;
               if (len2 > 1.0E-6) {
                  double invLen = 1.0 / Math.sqrt(len2);
                  double dot = vx * invLen * this.smashForwardX + vz * invLen * this.smashForwardZ;
                  if (dot < CONE_COS) {
                     continue;
                  }
               }

               double hardnessLimit = this.getHardnessLimitForDistSqr(d2);
               int x = this.smashCenterX + dx;
               int z = this.smashCenterZ + dz;

               for (int y = this.smashFootY; y <= this.smashHeadY; y++) {
                  this.smashOps.add(new DemigodDelayedMeleeGoal.SmashOp(x, y, z, d2, hardnessLimit));
               }
            }
         }
      }

      this.smashOps
         .sort(
            Comparator.<DemigodDelayedMeleeGoal.SmashOp>comparingDouble(op -> op.distSqr)
               .thenComparingInt(op -> op.y)
               .thenComparingInt(op -> op.x)
               .thenComparingInt(op -> op.z)
         );
      int totalOps = this.smashOps.size();
      if (totalOps <= 0) {
         this.terrainSmashActive = false;
         this.smashOpsPerTick = 1;
      } else {
         this.smashOpsPerTick = Math.max(1, (int)Math.ceil((double)totalOps / 30.0));
         this.smashOpsPerTick = Math.min(this.smashOpsPerTick, 240);
         this.terrainSmashActive = true;
      }
   }

   private void processTerrainSmash(ServerLevel level) {
      if (this.terrainSmashActive) {
         int budget = this.smashOpsPerTick;

         while (budget-- > 0) {
            if (this.smashOpIndex >= this.smashOps.size()) {
               this.terrainSmashActive = false;
               this.smashOps.clear();
               this.smashOpIndex = 0;
               return;
            }

            DemigodDelayedMeleeGoal.SmashOp op = this.smashOps.get(this.smashOpIndex++);
            this.smashPos.set(op.x, op.y, op.z);
            BlockState bs = level.getBlockState(this.smashPos);
            if (this.canSmashBlock(level, this.smashPos, bs, op.hardnessLimit)) {
               level.setBlock(this.smashPos, Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }
   }

   private boolean canSmashBlock(ServerLevel level, BlockPos p, BlockState bs, double hardnessLimit) {
      if (bs.isAir()) {
         return false;
      } else if (!bs.getFluidState().isEmpty()) {
         return false;
      } else if (bs.hasBlockEntity()) {
         return false;
      } else if (bs.is((Block)ThedullingModBlocks.DIVINE_CRYSTAL_CORE.get())) {
         return false;
      } else if (!bs.is(Blocks.BEDROCK) && !bs.is(Blocks.BARRIER) && !bs.is(Blocks.END_PORTAL_FRAME)) {
         float hardness = bs.getDestroySpeed(level, p);
         return hardness < 0.0F ? false : (double)hardness < hardnessLimit;
      } else {
         return false;
      }
   }

   private boolean isValidTarget(LivingEntity t) {
      if (t == null || !t.isAlive()) {
         return false;
      } else {
         return !(t instanceof Player p) ? true : !p.isSpectator() && !p.isCreative();
      }
   }

   private float getDesiredYawTo(LivingEntity target) {
      Vec3 to = target.position().subtract(this.mob.position());
      double dx = to.x;
      double dz = to.z;
      return dx * dx + dz * dz < 1.0E-6 ? this.mob.getYRot() : (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
   }

   private boolean isFacingTarget(LivingEntity target, float maxDeg) {
      float desired = this.getDesiredYawTo(target);
      float delta = Mth.wrapDegrees(desired - this.mob.getYRot());
      return Math.abs(delta) <= maxDeg;
   }

   private void turnTowardTarget(LivingEntity target, float maxDegPerTick) {
      float desired = this.getDesiredYawTo(target);
      float newYaw = Mth.approachDegrees(this.mob.getYRot(), desired, maxDegPerTick);
      this.mob.setYRot(newYaw);
      this.mob.setYHeadRot(newYaw);
      this.mob.yBodyRot = newYaw;
      this.mob.yBodyRotO = newYaw;
   }

   private void beginSlam() {
      if (!this.isDirectorBusy()) {
         this.inAttack = true;
         this.animTick = 0;
         this.didHit = false;
         this.lockedYaw = this.mob.getYRot();
         this.lockedPitch = this.mob.getXRot();
         this.mob.setSlamLocked(true);
         this.mob.getNavigation().stop();
         this.mob.setDeltaMovement(Vec3.ZERO);
         this.setMeleeActive(true);
         this.mob.triggerSlamAnim();
      }
   }

   private static final class SmashOp {
      final int x;
      final int y;
      final int z;
      final double distSqr;
      final double hardnessLimit;

      SmashOp(int x, int y, int z, double distSqr, double hardnessLimit) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.distSqr = distSqr;
         this.hardnessLimit = hardnessLimit;
      }
   }
}
