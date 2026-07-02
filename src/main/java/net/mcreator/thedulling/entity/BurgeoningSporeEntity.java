package net.mcreator.thedulling.entity;

import java.util.List;
import net.mcreator.thedulling.BurgeoningBloomHelper;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class BurgeoningSporeEntity extends PathfinderMob {
   private static final int MAX_LIFETIME_TICKS = 200;
   private static final double SPORE_SEPARATION_RADIUS = 4.0;
   private static final int WANDER_HORIZONTAL_RANGE = 12;
   private static final int WANDER_VERTICAL_RANGE = 4;
   private static final int SETTLE_SEARCH_RADIUS = 14;
   private int wanderDuration = -1;
   private boolean settling = false;
   private BlockPos settleGroundPos = null;
   private Vec3 moveTarget = null;
   private int retargetCooldown = 0;

   public BurgeoningSporeEntity(SpawnEntity packet, Level world) {
      this((EntityType<BurgeoningSporeEntity>)ThedullingModEntities.BURGEONING_SPORE.get(), world);
   }

   public BurgeoningSporeEntity(EntityType<BurgeoningSporeEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.noCulling = true;
      this.moveControl = new FlyingMoveControl(this, 20, true);
      this.setNoGravity(true);
      this.setInvisible(true);
   }

   protected void registerGoals() {
   }

   protected PathNavigation createNavigation(Level level) {
      FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
      navigation.setCanOpenDoors(false);
      navigation.setCanFloat(true);
      navigation.setCanPassDoors(true);
      return navigation;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MAX_HEALTH, 8.0)
         .add(Attributes.FLYING_SPEED, 0.5)
         .add(Attributes.MOVEMENT_SPEED, 0.35)
         .add(Attributes.FOLLOW_RANGE, 16.0);
   }

   public boolean isPushable() {
      return false;
   }

   protected void doPush(Entity entityIn) {
   }

   protected void pushEntities() {
   }

   public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public boolean canBeAffected(MobEffectInstance effectInstance) {
      return false;
   }

   public boolean isInvulnerableTo(DamageSource source) {
      return true;
   }

   public void tick() {
      super.tick();
      this.fallDistance = 0.0F;
      if (this.tickCount > 200) {
         this.discard();
      } else if (this.level().isClientSide()) {
         this.spawnClientParticles();
      } else {
         this.setDeltaMovement(this.getDeltaMovement().multiply(0.93, 0.93, 0.93));
         if (this.wanderDuration < 0) {
            this.wanderDuration = 80 + this.random.nextInt(21);
         }

         if (!this.settling) {
            this.handleWanderPhase();
         } else {
            this.handleSettlePhase();
         }
      }
   }

   private void spawnClientParticles() {
      int interval = this.settling ? 8 : 4;
      if (this.tickCount % interval == 0) {
         double ox = (this.random.nextDouble() - 0.5) * 0.55;
         double oy = (this.random.nextDouble() - 0.5) * 0.35;
         double oz = (this.random.nextDouble() - 0.5) * 0.55;
         this.level().addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, this.getX() + ox, this.getY() + 0.15 + oy, this.getZ() + oz, 0.0, 0.005, 0.0);
      }
   }

   private void handleWanderPhase() {
      if (this.tickCount >= this.wanderDuration) {
         this.settling = true;
         this.settleGroundPos = this.findNearestSolidBlock();
         if (this.settleGroundPos == null) {
            this.discard();
         }
      } else {
         if (this.retargetCooldown > 0) {
            this.retargetCooldown--;
         }

         if (this.moveTarget == null || this.retargetCooldown <= 0 || this.distanceToSqr(this.moveTarget.x, this.moveTarget.y, this.moveTarget.z) < 1.8) {
            this.moveTarget = this.pickRandomAirTarget();
            this.retargetCooldown = 18 + this.random.nextInt(13);
         }

         if (this.moveTarget != null) {
            this.getMoveControl().setWantedPosition(this.moveTarget.x, this.moveTarget.y, this.moveTarget.z, 0.55);
         }
      }
   }

   private void handleSettlePhase() {
      if (this.settleGroundPos == null) {
         this.discard();
      } else {
         Vec3 perch = Vec3.atCenterOf(this.settleGroundPos).add(0.0, 1.05, 0.0);
         this.getMoveControl().setWantedPosition(perch.x, perch.y, perch.z, 0.4);
         if (this.distanceToSqr(perch.x, perch.y, perch.z) <= 0.6) {
            this.getNavigation().stop();
            this.setDeltaMovement(Vec3.ZERO);
            this.moveTo(perch.x, perch.y, perch.z, this.getYRot(), this.getXRot());
            if (this.level() instanceof ServerLevel serverLevel) {
               BurgeoningBloomHelper.bloom(serverLevel, this.settleGroundPos, this.random);
            }

            this.discard();
         }
      }
   }

   private Vec3 pickRandomAirTarget() {
      List<BurgeoningSporeEntity> nearbySpores = this.getNearbySpores(4.0);
      Vec3 away = this.buildSporeAvoidanceVector(nearbySpores);
      Vec3 best = null;
      double bestScore = -Double.MAX_VALUE;

      for (int tries = 0; tries < 10; tries++) {
         double dx = (this.random.nextDouble() * 2.0 - 1.0) * 12.0 + away.x * 8.0;
         double dy = (this.random.nextDouble() * 2.0 - 1.0) * 4.0 + away.y * 2.0;
         double dz = (this.random.nextDouble() * 2.0 - 1.0) * 12.0 + away.z * 8.0;
         BlockPos testPos = BlockPos.containing(this.getX() + dx, this.getY() + dy, this.getZ() + dz);
         BlockState state = this.level().getBlockState(testPos);
         BlockState stateAbove = this.level().getBlockState(testPos.above());
         if (state.isAir() && stateAbove.isAir()) {
            Vec3 candidate = Vec3.atCenterOf(testPos);
            double nearestSporeDist = this.nearestSporeDistanceSqr(candidate, nearbySpores);
            double travelDist = candidate.distanceToSqr(this.position());
            double score = nearbySpores.isEmpty() ? -travelDist : nearestSporeDist - travelDist * 0.08;
            if (score > bestScore) {
               bestScore = score;
               best = candidate;
            }
         }
      }

      return best != null
         ? best
         : this.position()
            .add(away.scale(6.0))
            .add((this.random.nextDouble() - 0.5) * 4.0, (this.random.nextDouble() - 0.5) * 2.0, (this.random.nextDouble() - 0.5) * 4.0);
   }

   private BlockPos findNearestSolidBlock() {
      BlockPos origin = this.blockPosition();
      List<BurgeoningSporeEntity> nearbySpores = this.getNearbySpores(4.0);
      BlockPos best = null;
      double bestScore = -Double.MAX_VALUE;
      BlockPos fallbackNearest = null;
      double fallbackNearestDist = Double.MAX_VALUE;

      for (int dx = -14; dx <= 14; dx++) {
         for (int dz = -14; dz <= 14; dz++) {
            BlockPos found = this.findUsableInColumn(origin.offset(dx, 0, dz));
            if (found != null) {
               double travelDist = found.distSqr(origin);
               if (travelDist < fallbackNearestDist) {
                  fallbackNearestDist = travelDist;
                  fallbackNearest = found.immutable();
               }

               double nearestSporeDist = this.nearestSporeDistanceSqr(Vec3.atCenterOf(found).add(0.0, 1.05, 0.0), nearbySpores);
               double score = nearbySpores.isEmpty() ? -travelDist : nearestSporeDist - travelDist * 0.25;
               if (score > bestScore) {
                  bestScore = score;
                  best = found.immutable();
               }
            }
         }
      }

      return best != null ? best : fallbackNearest;
   }

   private List<BurgeoningSporeEntity> getNearbySpores(double radius) {
      return this.level()
         .getEntitiesOfClass(
            BurgeoningSporeEntity.class, this.getBoundingBox().inflate(radius), spore -> spore != this && spore.isAlive() && !spore.isRemoved()
         );
   }

   private Vec3 buildSporeAvoidanceVector(List<BurgeoningSporeEntity> nearbySpores) {
      Vec3 away = Vec3.ZERO;

      for (BurgeoningSporeEntity other : nearbySpores) {
         Vec3 diff = this.position().subtract(other.position());
         double distSqr = Math.max(diff.lengthSqr(), 0.01);
         if (!(distSqr > 16.0)) {
            away = away.add(diff.normalize().scale(1.0 / distSqr));
         }
      }

      return away.lengthSqr() > 1.0E-4 ? away.normalize() : Vec3.ZERO;
   }

   private double nearestSporeDistanceSqr(Vec3 pos, List<BurgeoningSporeEntity> nearbySpores) {
      if (nearbySpores.isEmpty()) {
         return Double.MAX_VALUE;
      } else {
         double nearest = Double.MAX_VALUE;

         for (BurgeoningSporeEntity other : nearbySpores) {
            double d = pos.distanceToSqr(other.position());
            if (d < nearest) {
               nearest = d;
            }
         }

         return nearest;
      }
   }

   private BlockPos findUsableInColumn(BlockPos base) {
      for (int dy = 2; dy >= -4; dy--) {
         BlockPos pos = base.offset(0, dy, 0);
         BlockState state = this.level().getBlockState(pos);
         BlockState above = this.level().getBlockState(pos.above());
         if (this.isUsableSettleBlock(pos, state, above)) {
            return pos;
         }
      }

      return null;
   }

   private boolean isUsableSettleBlock(BlockPos pos, BlockState state, BlockState above) {
      return state.isFaceSturdy(this.level(), pos, Direction.UP) && (above.isAir() || this.isReplaceableOrLiquid(above));
   }

   private boolean isReplaceableOrLiquid(BlockState state) {
      return !state.getFluidState().isEmpty() || state.canBeReplaced();
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(0.6F);
   }
}
