package net.mcreator.thedulling.entity;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.block.SecurityBlockBlock;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

public class ActiveSecurityBlockEntity extends PathfinderMob {
   private static final EntityDataAccessor<Boolean> DATA_FRIENDLY = SynchedEntityData.defineId(ActiveSecurityBlockEntity.class, EntityDataSerializers.BOOLEAN);
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final double MOVE_SPEED = 0.18;
   private static final double ATTACK_RANGE = 8.0;
   private static final double DEACTIVATE_RANGE = 16.0;
   private static final int FIRE_INTERVAL_TICKS = 40;
   private static final ResourceLocation LASERPEW_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "laserpew");
   private static final int AXIS_NONE = 0;
   private static final int AXIS_X = 1;
   private static final int AXIS_Y = 2;
   private static final int AXIS_Z = 3;
   private static final int AXIS_SWITCH_PAUSE_TICKS = 4;
   private static final int SHOT_PAUSE_TICKS = 6;
   private static final int MIN_HOVER_CLEARANCE = 2;
   private static final int MAX_FLOOR_SCAN = 12;
   private static final double PRE_SHOT_DASH_DISTANCE = 1.0;
   private int currentMoveAxis = 0;
   private int axisPauseTicks = 0;
   private int shotPauseTicks = 0;
   @Nullable
   private UUID targetUUID;
   private int fireCooldown = 0;

   public ActiveSecurityBlockEntity(EntityType<? extends ActiveSecurityBlockEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
      this.xpReward = 0;
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.FOLLOW_RANGE, 16.0);
   }

   protected void registerGoals() {
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(DATA_FRIENDLY, false);
   }

   public boolean isFriendly() {
      return (Boolean)this.entityData.get(DATA_FRIENDLY);
   }

   public void setFriendly(boolean friendly) {
      this.entityData.set(DATA_FRIENDLY, friendly);
   }

   public void setSecurityTarget(@Nullable LivingEntity target) {
      this.targetUUID = target != null ? target.getUUID() : null;
   }

   @Nullable
   private LivingEntity getSecurityTarget() {
      if (this.targetUUID != null && this.level() instanceof ServerLevel level) {
         return level.getEntity(this.targetUUID) instanceof LivingEntity living ? living : null;
      } else {
         return null;
      }
   }

   public void tick() {
      super.tick();
      this.noPhysics = true;
      this.setNoGravity(true);
      this.resetFallDistance();
      this.clearFire();
      this.setYRot(0.0F);
      this.setXRot(0.0F);
      this.yHeadRot = 0.0F;
      this.yBodyRot = 0.0F;
      this.yRotO = 0.0F;
      this.xRotO = 0.0F;
      if (this.level() instanceof ServerLevel level) {
         if (this.fireCooldown > 0) {
            this.fireCooldown--;
         }

         if (this.axisPauseTicks > 0) {
            this.axisPauseTicks--;
         }

         if (this.shotPauseTicks > 0) {
            this.shotPauseTicks--;
         }

         LivingEntity target = this.getSecurityTarget();
         if (!isStillValidTarget(target, this.isFriendly())) {
            target = findNearestValidTarget(level, this.position(), this.isFriendly(), 16.0);
            this.setSecurityTarget(target);
         }

         if (target == null) {
            this.deactivate();
         } else {
            double distSqr = this.distanceToSqr(target);
            if (distSqr > 256.0) {
               this.deactivate();
            } else {
               double minHoverY = this.getMinimumHoverBaseY();
               if (this.getY() + 1.0E-4 < minHoverY) {
                  this.riseToHoverHeight(minHoverY);
               } else {
                  boolean clearShot = this.hasClearShot(target);
                  if (!(distSqr > 64.0) && clearShot) {
                     this.snapToGrid();
                     if (this.shotPauseTicks > 0) {
                        return;
                     }

                     if (this.fireCooldown <= 0) {
                        this.performPreShotDash(target);
                        if (this.hasClearShot(target)) {
                           this.fireAt(target);
                           this.fireCooldown = 40;
                           this.shotPauseTicks = 6;
                        }
                     }
                  } else {
                     if (this.shotPauseTicks > 0) {
                        this.snapToGrid();
                        return;
                     }

                     this.slideToward(target);
                  }
               }
            }
         }
      }
   }

   private void slideToward(LivingEntity target) {
      double cx = this.getX();
      double cy = this.getY();
      double cz = this.getZ();
      double snappedX = Math.floor(cx) + 0.5;
      double snappedY = Math.floor(cy);
      double snappedZ = Math.floor(cz) + 0.5;
      double dx = target.getX() - cx;
      double desiredY = Math.max(target.getEyeY() - 0.5, this.getMinimumHoverBaseY());
      double dy = desiredY - cy;
      double dz = target.getZ() - cz;
      ActiveSecurityBlockEntity.MoveCandidate best = null;
      best = this.considerCandidate(best, target, 1, Math.signum(dx), cx + Math.signum(dx) * 0.18, snappedY, snappedZ, dx);
      best = this.considerCandidate(best, target, 2, Math.signum(dy), snappedX, cy + Math.signum(dy) * 0.18, snappedZ, dy);
      best = this.considerCandidate(best, target, 3, Math.signum(dz), snappedX, snappedY, cz + Math.signum(dz) * 0.18, dz);
      best = this.considerCandidate(best, target, 1, -Math.signum(dx), cx - Math.signum(dx) * 0.18, snappedY, snappedZ, dx);
      best = this.considerCandidate(best, target, 2, -Math.signum(dy), snappedX, cy - Math.signum(dy) * 0.18, snappedZ, dy);
      best = this.considerCandidate(best, target, 3, -Math.signum(dz), snappedX, snappedY, cz - Math.signum(dz) * 0.18, dz);
      if (best == null) {
         this.currentMoveAxis = 0;
         this.snapToGrid();
      } else {
         if (this.currentMoveAxis == 0) {
            this.currentMoveAxis = best.axis;
         } else if (best.axis != this.currentMoveAxis) {
            if (this.axisPauseTicks <= 0) {
               this.currentMoveAxis = best.axis;
               this.axisPauseTicks = 4;
            }

            this.snapToGrid();
            return;
         }

         if (this.axisPauseTicks > 0) {
            this.snapToGrid();
         } else {
            this.setPos(best.x, best.y, best.z);
         }
      }
   }

   private double getMinimumHoverBaseY() {
      BlockPos origin = BlockPos.containing(this.getX(), this.getY(), this.getZ());

      for (int i = 0; i <= 12; i++) {
         BlockPos check = origin.below(i);
         if (this.level().getBlockState(check).blocksMotion()) {
            return (double)check.getY() + 3.0;
         }
      }

      return this.getY();
   }

   private void riseToHoverHeight(double minHoverY) {
      double snappedX = Math.floor(this.getX()) + 0.5;
      double snappedZ = Math.floor(this.getZ()) + 0.5;
      if (this.currentMoveAxis == 0) {
         this.currentMoveAxis = 2;
      } else if (this.currentMoveAxis != 2) {
         if (this.axisPauseTicks <= 0) {
            this.currentMoveAxis = 2;
            this.axisPauseTicks = 4;
         }

         this.snapToGrid();
         return;
      }

      if (this.axisPauseTicks > 0) {
         this.snapToGrid();
      } else {
         double nextY = Math.min(this.getY() + 0.18, minHoverY);
         if (this.canOccupy(snappedX, nextY, snappedZ)) {
            this.setPos(snappedX, nextY, snappedZ);
         } else {
            this.snapToGrid();
         }
      }
   }

   private void performPreShotDash(LivingEntity target) {
      double minHoverY = this.getMinimumHoverBaseY();
      int start = this.random.nextInt(6);

      for (int i = 0; i < 6; i++) {
         int dir = (start + i) % 6;
         double nx = this.getX();
         double ny = this.getY();
         double nz = this.getZ();
         int axis = 0;
         switch (dir) {
            case 0:
               nx++;
               axis = 1;
               break;
            case 1:
               nx--;
               axis = 1;
               break;
            case 2:
               nz++;
               axis = 3;
               break;
            case 3:
               nz--;
               axis = 3;
               break;
            case 4:
               ny++;
               axis = 2;
               break;
            case 5:
               double downY = ny - 1.0;
               if (downY + 1.0E-4 < minHoverY) {
                  continue;
               }

               ny = downY;
               axis = 2;
         }

         if (axis != 1) {
            nx = Math.floor(nx) + 0.5;
         }

         if (axis != 2) {
            ny = Math.floor(ny);
         }

         if (axis != 3) {
            nz = Math.floor(nz) + 0.5;
         }

         if (this.canOccupy(nx, ny, nz) && this.hasClearShotFrom(nx, ny, nz, target)) {
            this.currentMoveAxis = axis;
            this.setPos(nx, ny, nz);
            return;
         }
      }
   }

   private ActiveSecurityBlockEntity.MoveCandidate considerCandidate(
      @Nullable ActiveSecurityBlockEntity.MoveCandidate best, LivingEntity target, int axis, double sign, double x, double y, double z, double desiredDelta
   ) {
      if (sign == 0.0) {
         return best;
      } else if (!this.canOccupy(x, y, z)) {
         return best;
      } else {
         double score = target.distanceToSqr(x, y + 0.5, z);
         if (Math.signum(desiredDelta) != 0.0 && sign != Math.signum(desiredDelta)) {
            score += 6.0;
         }

         if (this.hasClearShotFrom(x, y, z, target)) {
            score -= 8.0;
         }

         ActiveSecurityBlockEntity.MoveCandidate candidate = new ActiveSecurityBlockEntity.MoveCandidate(axis, x, y, z, score);
         return best != null && !(candidate.score < best.score) ? best : candidate;
      }
   }

   private boolean canOccupy(double x, double y, double z) {
      AABB moved = this.getBoundingBox().move(x - this.getX(), y - this.getY(), z - this.getZ());
      return this.level().noCollision(this, moved);
   }

   private boolean hasClearShot(LivingEntity target) {
      return this.hasClearShotFrom(this.getX(), this.getY(), this.getZ(), target);
   }

   private boolean hasClearShotFrom(double x, double y, double z, LivingEntity target) {
      Vec3 start = new Vec3(x, y + 0.5, z);
      Vec3 end = target.getEyePosition();
      HitResult hit = this.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, this));
      return hit.getType() == Type.MISS;
   }

   private void snapToGrid() {
      BlockPos pos = BlockPos.containing(this.getX(), this.getY(), this.getZ());
      double snappedY = Math.max((double)pos.getY(), this.getMinimumHoverBaseY());
      this.setPos((double)pos.getX() + 0.5, snappedY, (double)pos.getZ() + 0.5);
   }

   private void fireAt(LivingEntity target) {
      if (this.hasClearShot(target)) {
         ArcaneOrbEntity orb = new ArcaneOrbEntity((EntityType<? extends ArcaneOrbEntity>)ThedullingModEntities.ARCANE_ORB.get(), this.level());
         orb.setOwner(this);
         Vec3 spawnPos = new Vec3(this.getX(), this.getY() + 0.5, this.getZ());
         Vec3 dir = target.getEyePosition().subtract(spawnPos);
         orb.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
         orb.shoot(dir);
         this.level().addFreshEntity(orb);
         SoundEvent pew = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(LASERPEW_ID);
         if (pew != null) {
            this.level().playSound(null, this.getX(), this.getY() + 0.5, this.getZ(), pew, SoundSource.HOSTILE, 1.0F, 0.6F + this.random.nextFloat() * 0.1F);
         }
      }
   }

   protected SoundEvent getHurtSound(DamageSource source) {
      return SoundEvents.STONE_HIT;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.getDirectEntity() instanceof LivingEntity attacker && attacker.getMainHandItem().is(ItemTags.PICKAXES)) {
         amount *= 3.0F;
      }

      return super.hurt(source, amount);
   }

   public void die(DamageSource source) {
      if (this.level() instanceof ServerLevel level) {
         level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.5, this.getZ(), 12, 0.25, 0.25, 0.25, 0.02);
      }

      this.level().playSound(null, this.getX(), this.getY() + 0.5, this.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.0F, 1.5F);
      super.die(source);
   }

   private void deactivate() {
      if (!(this.level() instanceof ServerLevel level)) {
         this.discard();
      } else {
         BlockPos var4 = BlockPos.containing(this.getX(), this.getY(), this.getZ());
         BlockState state = (BlockState)((net.minecraft.world.level.block.Block)ThedullingModBlocks.SECURITY_BLOCK.get())
            .defaultBlockState()
            .setValue(SecurityBlockBlock.FRIENDLY, this.isFriendly());
         if (level.getBlockState(var4).isAir() && level.getFluidState(var4).isEmpty()) {
            level.setBlock(var4, state, 3);
         } else {
            level.setBlock(var4.above(), state, 3);
         }

         this.discard();
      }
   }

   private static boolean isStillValidTarget(@Nullable LivingEntity entity, boolean friendly) {
      if (entity != null && entity.isAlive()) {
         if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         if (friendly) {
            return !(entity instanceof Player) && entity instanceof Enemy;
         } else {
            return entity instanceof Player ? true : entity.getType().is(DULL_TAG);
         }
      } else {
         return false;
      }
   }

   @Nullable
   public static LivingEntity findNearestValidTarget(ServerLevel level, Vec3 origin, boolean friendly, double range) {
      AABB box = new AABB(origin, origin).inflate(range);
      if (!friendly) {
         Player nearestPlayer = level.getNearestPlayer(origin.x, origin.y, origin.z, range, entity -> {
            if (entity instanceof Player player && player.isAlive() && !player.isCreative() && !player.isSpectator()) {
               return true;
            }

            return false;
         });
         if (nearestPlayer != null) {
            return nearestPlayer;
         } else {
            List<LivingEntity> dulls = level.getEntitiesOfClass(
               LivingEntity.class, box, entity -> entity.isAlive() && !(entity instanceof Player) && entity.getType().is(DULL_TAG)
            );
            return nearestByDistance(dulls, origin);
         }
      } else {
         List<LivingEntity> hostiles = level.getEntitiesOfClass(
            LivingEntity.class, box, entity -> entity.isAlive() && !(entity instanceof Player) && entity instanceof Enemy
         );
         return nearestByDistance(hostiles, origin);
      }
   }

   @Nullable
   private static LivingEntity nearestByDistance(List<LivingEntity> entities, Vec3 origin) {
      return entities.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(origin))).orElse(null);
   }

   public void travel(Vec3 travelVector) {
   }

   public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
      return false;
   }

   public boolean fireImmune() {
      return false;
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putBoolean("Friendly", this.isFriendly());
      if (this.targetUUID != null) {
         tag.putUUID("TargetUUID", this.targetUUID);
      }

      tag.putInt("FireCooldown", this.fireCooldown);
      tag.putInt("CurrentMoveAxis", this.currentMoveAxis);
      tag.putInt("AxisPauseTicks", this.axisPauseTicks);
      tag.putInt("ShotPauseTicks", this.shotPauseTicks);
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.setFriendly(tag.getBoolean("Friendly"));
      this.targetUUID = tag.hasUUID("TargetUUID") ? tag.getUUID("TargetUUID") : null;
      this.fireCooldown = tag.getInt("FireCooldown");
      this.currentMoveAxis = tag.getInt("CurrentMoveAxis");
      this.axisPauseTicks = tag.getInt("AxisPauseTicks");
      this.shotPauseTicks = tag.getInt("ShotPauseTicks");
   }

   private static class MoveCandidate {
      private final int axis;
      private final double x;
      private final double y;
      private final double z;
      private final double score;

      private MoveCandidate(int axis, double x, double y, double z, double score) {
         this.axis = axis;
         this.x = x;
         this.y = y;
         this.z = z;
         this.score = score;
      }
   }
}
