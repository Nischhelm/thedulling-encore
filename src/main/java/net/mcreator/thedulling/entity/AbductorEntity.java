package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.animation.AnimationController.State;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class AbductorEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(AbductorEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(AbductorEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(AbductorEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "dull"));
   private static final int MAX_VICTIMS = 4;
   private static final double PULL_STRENGTH_PER_TICK = 0.3;
   private static final double CAPTURE_RADIUS = 3.0;
   private static final double CAPTURE_RADIUS_SQR = 9.0;
   private static final int COOLDOWN_TICKS = 100;
   private static final double SCAN_RADIUS_DEFAULT = 32.0;
   private static final int SCAN_PERIOD_TICKS = 20;
   private static final int LOS_PERIOD_TICKS = 10;
   private static final int HAZARD_PERIOD_TICKS = 10;
   private static final double ALT_FLOOR_CLEAR = 4.0;
   private static final double ALT_CEIL_CLEAR = 4.0;
   private static final double ALT_TARGET_MID = 8.0;
   private static final int BAND_RESAMPLE_TICKS = 60;
   private static final int AIR_BAND_SEARCH_DOWN = 64;
   private static final int AIR_BAND_SEARCH_UP = 64;
   private final Map<UUID, Long> victimCooldownUntil = new HashMap<>();
   private final AbductorEntity.SetWithIterationOrder activeVictims = new AbductorEntity.SetWithIterationOrder();
   private static final Map<UUID, UUID> ACTIVE_ABDUCTIONS_BY_VICTIM = new HashMap<>();
   private int scanTicker = 0;
   private int bandTicker = 0;
   private double cachedMinY = Double.NaN;
   private double cachedMaxY = Double.NaN;
   private final MutableBlockPos scratch = new MutableBlockPos();

   public AbductorEntity(SpawnEntity packet, Level world) {
      this((EntityType<AbductorEntity>)ThedullingModEntities.ABDUCTOR.get(), world);
   }

   public AbductorEntity(EntityType<AbductorEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.moveControl = new FlyingMoveControl(this, 12, true);
      this.setNoGravity(true);
      this.scanTicker = this.random.nextInt(20);
      this.bandTicker = this.random.nextInt(60);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "abductorfinal");
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected PathNavigation createNavigation(Level world) {
      return new FlyingPathNavigation(this, world);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(1, new AbductorEntity.TractorBeamGoal());
      this.goalSelector.addGoal(2, new AbductorEntity.MaintainAltitudeGoal(1.05));
      this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullmoan"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean causeFallDamage(float l, float d, DamageSource src) {
      return false;
   }

   public boolean hurt(DamageSource src, float amt) {
      if (src.is(DamageTypes.FALL)) {
         return false;
      } else if (src.is(DamageTypes.DROWN)) {
         return false;
      } else {
         return "inWall".equals(src.getMsgId()) ? false : super.hurt(src, amt);
      }
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putString("Texture", this.getTexture());
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.contains("Texture")) {
         this.setTexture(tag.getString("Texture"));
      }

      this.releaseAllVictims(false);
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide) {
         this.releaseAllVictims(false);
      }

      super.remove(reason);
   }

   public void baseTick() {
      super.baseTick();
   }

   public EntityDimensions getDimensions(Pose p) {
      return super.getDimensions(p).scale(1.0F);
   }

   protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
      if (!this.level().isClientSide) {
         this.refreshAirBandIfNeeded();
         if (!Double.isNaN(this.cachedMinY) && !Double.isNaN(this.cachedMaxY)) {
            double y = this.getY();
            double clamped = Mth.clamp(y, this.cachedMinY, this.cachedMaxY);
            if (Math.abs(clamped - y) > 0.01) {
               this.setPos(this.getX(), clamped, this.getZ());
            }
         }
      }
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.4)
         .add(Attributes.FLYING_SPEED, 0.4)
         .add(Attributes.MAX_HEALTH, 20.0)
         .add(Attributes.ARMOR, 2.0)
         .add(Attributes.ATTACK_DAMAGE, 0.0)
         .add(Attributes.FOLLOW_RANGE, 32.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
   }

   private PlayState movementPredicate(AnimationState<?> event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
   }

   private PlayState procedurePredicate(AnimationState<?> event) {
      if (!this.animationprocedure.equals("empty") && event.getController().getAnimationState() == State.STOPPED
         || !this.animationprocedure.equals(this.prevAnim) && !this.animationprocedure.equals("empty")) {
         if (!this.animationprocedure.equals(this.prevAnim)) {
            event.getController().forceAnimationReset();
         }

         event.getController().setAnimation(RawAnimation.begin().thenPlay(this.animationprocedure));
         if (event.getController().getAnimationState() == State.STOPPED) {
            this.animationprocedure = "empty";
            event.getController().forceAnimationReset();
         }
      } else if (this.animationprocedure.equals("empty")) {
         this.prevAnim = "empty";
         return PlayState.STOP;
      }

      this.prevAnim = this.animationprocedure;
      return PlayState.CONTINUE;
   }

   protected void tickDeath() {
      this.deathTime++;
      if (this.deathTime == 20) {
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
   }

   public String getSyncedAnimation() {
      return (String)this.entityData.get(ANIMATION);
   }

   public void setAnimation(String animation) {
      this.entityData.set(ANIMATION, animation);
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 4, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private boolean hasLineOfSightVec(Vec3 from, Vec3 to) {
      ClipContext ctx = new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, this);
      return this.level().clip(ctx).getType() == Type.MISS;
   }

   private boolean isDull(LivingEntity le) {
      if (le == null) {
         return false;
      } else if (le.getType().is(DULL_TAG)) {
         return true;
      } else {
         return le.getAttributes() != null && ThedullingModAttributes.DULL != null && ThedullingModAttributes.DULL.get() != null
            ? le.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               && le.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
            : false;
      }
   }

   private static boolean isProtectedPlayer(LivingEntity e) {
      return !(e instanceof Player p) ? false : p.isCreative() || p.isSpectator();
   }

   private boolean isAlreadyBeingAbducted(LivingEntity candidate) {
      if (candidate == null) {
         return false;
      } else {
         UUID victimId = candidate.getUUID();
         UUID owner = ACTIVE_ABDUCTIONS_BY_VICTIM.get(victimId);
         return owner != null && !owner.equals(this.getUUID());
      }
   }

   private boolean isVictimOnCooldown(UUID id) {
      Long until = this.victimCooldownUntil.get(id);
      if (until == null) {
         return false;
      } else {
         long now = this.level().getGameTime();
         if (now < until) {
            return true;
         } else {
            this.victimCooldownUntil.remove(id);
            return false;
         }
      }
   }

   private boolean claimVictim(LivingEntity victim) {
      if (victim != null && victim.isAlive()) {
         UUID victimId = victim.getUUID();
         UUID selfId = this.getUUID();
         UUID existingOwner = ACTIVE_ABDUCTIONS_BY_VICTIM.get(victimId);
         if (existingOwner != null && !existingOwner.equals(selfId)) {
            return false;
         } else {
            ACTIVE_ABDUCTIONS_BY_VICTIM.put(victimId, selfId);
            this.activeVictims.add(victimId);
            return true;
         }
      } else {
         return false;
      }
   }

   private void releaseVictimBookkeeping(UUID victimId, boolean applyCooldown) {
      UUID selfId = this.getUUID();
      UUID owner = ACTIVE_ABDUCTIONS_BY_VICTIM.get(victimId);
      if (selfId.equals(owner)) {
         ACTIVE_ABDUCTIONS_BY_VICTIM.remove(victimId);
      }

      if (applyCooldown) {
         this.victimCooldownUntil.put(victimId, this.level().getGameTime() + 100L);
      }
   }

   private void releaseAllVictims(boolean applyCooldown) {
      if (!this.activeVictims.isEmpty()) {
         for (UUID id : this.activeVictims.copy()) {
            this.releaseVictimBookkeeping(id, applyCooldown);
         }

         this.activeVictims.clear();
      }
   }

   private void refreshAirBandIfNeeded() {
      if (!this.level().isClientSide) {
         if (++this.bandTicker % 60 == 0) {
            int x = Mth.floor(this.getX());
            int z = Mth.floor(this.getZ());
            int aroundY = Mth.floor(this.getY());
            int floor = this.sampleFloorY(x, aroundY, z);
            int ceil = this.sampleCeilingY(x, aroundY, z);
            double minY = floor == Integer.MIN_VALUE ? (double)aroundY - 6.0 : (double)floor + 4.0;
            double maxY = ceil == Integer.MAX_VALUE ? (double)aroundY + 12.0 : (double)ceil - 4.0;
            minY = Math.max((double)this.level().getMinBuildHeight() + 2.0, minY);
            maxY = Math.min((double)this.level().getMaxBuildHeight() - 2.0, maxY);
            if (maxY <= minY + 1.0) {
               minY = Mth.clamp((double)aroundY - 2.0, (double)this.level().getMinBuildHeight() + 2.0, (double)this.level().getMaxBuildHeight() - 4.0);
               maxY = Math.min((double)this.level().getMaxBuildHeight() - 2.0, minY + 8.0);
            }

            this.cachedMinY = minY;
            this.cachedMaxY = maxY;
         }
      }
   }

   private int sampleFloorY(int x, int startY, int z) {
      int worldMinY = this.level().getMinBuildHeight();
      int minSearchY = Math.max(worldMinY, startY - 64);
      this.scratch.set(x, Math.max(startY, minSearchY + 1), z);

      while (this.scratch.getY() > minSearchY) {
         if (!this.level().getBlockState(this.scratch).isAir()) {
            return this.scratch.getY();
         }

         this.scratch.move(0, -1, 0);
      }

      return Integer.MIN_VALUE;
   }

   private int sampleCeilingY(int x, int startY, int z) {
      int worldMaxY = this.level().getMaxBuildHeight() - 1;
      int maxSearchY = Math.min(worldMaxY, startY + 64);
      this.scratch.set(x, Math.min(startY, maxSearchY - 1), z);

      while (this.scratch.getY() < maxSearchY) {
         if (!this.level().getBlockState(this.scratch).isAir()) {
            return this.scratch.getY();
         }

         this.scratch.move(0, 1, 0);
      }

      return Integer.MAX_VALUE;
   }

   private class MaintainAltitudeGoal extends Goal {
      private final double speed;
      private Vec3 driftDir = Vec3.ZERO;
      private int driftTicks = 0;
      private int moveTicker = 0;

      public MaintainAltitudeGoal(double speed) {
         this.speed = speed;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         return AbductorEntity.this.activeVictims.isEmpty();
      }

      public boolean canContinueToUse() {
         return AbductorEntity.this.activeVictims.isEmpty();
      }

      public void tick() {
         if (AbductorEntity.this.activeVictims.isEmpty()) {
            AbductorEntity.this.refreshAirBandIfNeeded();
            if (--this.driftTicks <= 0) {
               double ang = AbductorEntity.this.getRandom().nextDouble() * Math.PI * 2.0;
               this.driftDir = new Vec3(Math.cos(ang), 0.0, Math.sin(ang));
               this.driftTicks = 60 + AbductorEntity.this.getRandom().nextInt(80);
            }

            double targetY = this.thisMidY();
            if (++this.moveTicker % 6 == 0) {
               Vec3 want = new Vec3(AbductorEntity.this.getX() + this.driftDir.x * 6.0, targetY, AbductorEntity.this.getZ() + this.driftDir.z * 6.0);
               AbductorEntity.this.moveControl.setWantedPosition(want.x, want.y, want.z, this.speed);
               float yaw = (float)(Mth.atan2(this.driftDir.z, this.driftDir.x) * 180.0 / Math.PI) - 90.0F;
               AbductorEntity.this.setYRot(yaw);
               AbductorEntity.this.yBodyRot = yaw;
               AbductorEntity.this.yHeadRot = yaw;
            }
         }
      }

      private double thisMidY() {
         if (!Double.isNaN(AbductorEntity.this.cachedMinY)
            && !Double.isNaN(AbductorEntity.this.cachedMaxY)
            && !(AbductorEntity.this.cachedMaxY <= AbductorEntity.this.cachedMinY)) {
            double floor = AbductorEntity.this.cachedMinY - 4.0;
            return Mth.clamp(floor + 8.0, AbductorEntity.this.cachedMinY, AbductorEntity.this.cachedMaxY);
         } else {
            return AbductorEntity.this.getY();
         }
      }
   }

   private static final class SetWithIterationOrder implements Iterable<UUID> {
      private final LinkedHashSet<UUID> backing = new LinkedHashSet<>();

      boolean add(UUID id) {
         return this.backing.add(id);
      }

      boolean contains(UUID id) {
         return this.backing.contains(id);
      }

      boolean isEmpty() {
         return this.backing.isEmpty();
      }

      int size() {
         return this.backing.size();
      }

      void clear() {
         this.backing.clear();
      }

      List<UUID> copy() {
         return new ArrayList<>(this.backing);
      }

      @Override
      public Iterator<UUID> iterator() {
         return this.backing.iterator();
      }
   }

   private class TractorBeamGoal extends Goal {
      private final Map<UUID, Long> nextLosCheckTick = new HashMap<>();
      private final Map<UUID, Long> nextHazardCheckTick = new HashMap<>();

      TractorBeamGoal() {
         this.setFlags(EnumSet.of(Flag.LOOK, Flag.TARGET));
      }

      public boolean canUse() {
         return true;
      }

      public boolean canContinueToUse() {
         return true;
      }

      public boolean isInterruptable() {
         return false;
      }

      public void tick() {
         if ((AbductorEntity.this.tickCount & 63) == 0) {
            this.cleanupExpiredCooldowns();
         }

         if (AbductorEntity.this.activeVictims.size() < 4 && ++AbductorEntity.this.scanTicker >= 20) {
            AbductorEntity.this.scanTicker = 0;
            this.scanForVictims(4 - AbductorEntity.this.activeVictims.size());
         }

         if (!AbductorEntity.this.activeVictims.isEmpty()) {
            long now = AbductorEntity.this.level().getGameTime();
            Vec3 beamOrigin = AbductorEntity.this.position().add(0.0, 0.5, 0.0);
            Iterator<UUID> it = AbductorEntity.this.activeVictims.iterator();

            while (it.hasNext()) {
               UUID id = it.next();
               if ((AbductorEntity.this.level() instanceof ServerLevel sl ? sl.getEntity(id) : null) instanceof LivingEntity le && le.isAlive()) {
                  Long nextLos = this.nextLosCheckTick.get(id);
                  if (nextLos == null || now >= nextLos) {
                     this.nextLosCheckTick.put(id, now + 10L);
                     boolean los = AbductorEntity.this.hasLineOfSightVec(le.getEyePosition(), beamOrigin);
                     if (!los) {
                        it.remove();
                        AbductorEntity.this.releaseVictimBookkeeping(id, true);
                        this.nextLosCheckTick.remove(id);
                        this.nextHazardCheckTick.remove(id);
                        continue;
                     }
                  }

                  Vec3 from = le.position();
                  Vec3 dir = beamOrigin.subtract(from);
                  double dist = dir.length();
                  if (dist > 0.001) {
                     Vec3 push = dir.scale(0.3 / Math.max(0.2, dist));
                     le.setDeltaMovement(le.getDeltaMovement().add(push));
                     le.hurtMarked = true;
                  }

                  Long nextHazard = this.nextHazardCheckTick.get(id);
                  if (nextHazard == null || now >= nextHazard) {
                     this.nextHazardCheckTick.put(id, now + 10L + (long)AbductorEntity.this.random.nextInt(4));
                     if (this.shouldDropNowOverHazard(le)) {
                        it.remove();
                        AbductorEntity.this.releaseVictimBookkeeping(id, true);
                        this.nextLosCheckTick.remove(id);
                        this.nextHazardCheckTick.remove(id);
                        continue;
                     }
                  }

                  if (AbductorEntity.this.distanceToSqr(le) <= 9.0) {
                     it.remove();
                     AbductorEntity.this.releaseVictimBookkeeping(id, true);
                     this.nextLosCheckTick.remove(id);
                     this.nextHazardCheckTick.remove(id);
                  } else if (AbductorEntity.this.level().isClientSide && (AbductorEntity.this.tickCount & 3) == 0) {
                     this.spawnBeamParticles(from, beamOrigin);
                  }
                  continue;
               }

               it.remove();
               AbductorEntity.this.releaseVictimBookkeeping(id, true);
               this.nextLosCheckTick.remove(id);
               this.nextHazardCheckTick.remove(id);
            }

            if (!AbductorEntity.this.activeVictims.isEmpty()) {
               AbductorEntity.this.getNavigation().stop();
               AbductorEntity.this.setDeltaMovement(AbductorEntity.this.getDeltaMovement().multiply(0.6, 0.6, 0.6));
            }
         }
      }

      private void cleanupExpiredCooldowns() {
         long now = AbductorEntity.this.level().getGameTime();
         AbductorEntity.this.victimCooldownUntil.entrySet().removeIf(e -> e.getValue() <= now);
      }

      private void scanForVictims(int need) {
         if (need > 0) {
            double radius = this.scanRadius();
            double radiusSqr = radius * radius;
            AABB box = AbductorEntity.this.getBoundingBox().inflate(radius, radius * 0.5, radius);
            List<LivingEntity> candidates = AbductorEntity.this.level().getEntitiesOfClass(LivingEntity.class, box, e -> this.isPotentialVictim(e, radiusSqr));
            if (!candidates.isEmpty()) {
               int maxConsidered = Math.min(candidates.size(), 32);

               while (need > 0) {
                  LivingEntity best = null;
                  int bestIndex = -1;
                  double bestDist = Double.MAX_VALUE;

                  for (int i = 0; i < maxConsidered; i++) {
                     LivingEntity candidate = candidates.get(i);
                     if (candidate != null) {
                        double d = AbductorEntity.this.distanceToSqr(candidate);
                        if (d < bestDist) {
                           bestDist = d;
                           best = candidate;
                           bestIndex = i;
                        }
                     }
                  }

                  if (best == null) {
                     break;
                  }

                  candidates.set(bestIndex, null);
                  if (AbductorEntity.this.claimVictim(best)) {
                     need--;
                  }
               }
            }
         }
      }

      private boolean isPotentialVictim(LivingEntity e, double radiusSqr) {
         if (e == null || !e.isAlive()) {
            return false;
         } else if (e == AbductorEntity.this) {
            return false;
         } else if (AbductorEntity.this.isDull(e)) {
            return false;
         } else if (AbductorEntity.isProtectedPlayer(e)) {
            return false;
         } else {
            UUID id = e.getUUID();
            if (AbductorEntity.this.activeVictims.contains(id)) {
               return false;
            } else if (AbductorEntity.this.isVictimOnCooldown(id)) {
               return false;
            } else {
               return AbductorEntity.this.isAlreadyBeingAbducted(e) ? false : AbductorEntity.this.distanceToSqr(e) <= radiusSqr;
            }
         }
      }

      private double scanRadius() {
         return AbductorEntity.this.getAttribute(Attributes.FOLLOW_RANGE) != null ? AbductorEntity.this.getAttribute(Attributes.FOLLOW_RANGE).getValue() : 32.0;
      }

      private boolean shouldDropNowOverHazard(LivingEntity le) {
         BlockPos base = le.blockPosition();

         for (int i = 0; i < 6; i++) {
            BlockPos p = base.below(i);
            if (AbductorEntity.this.level().isLoaded(p)) {
               BlockState st = AbductorEntity.this.level().getBlockState(p);
               if (st.getFluidState().isSource()) {
                  return true;
               }

               ResourceLocation key = ForgeRegistries.BLOCKS.getKey(st.getBlock());
               if (key != null) {
                  String path = key.getPath();
                  if (path.contains("lava") || path.contains("fire") || path.contains("magma")) {
                     return true;
                  }
               }
               continue;
            }
            break;
         }

         AABB below = new AABB(le.getX() - 0.6, le.getY() - 3.0, le.getZ() - 0.6, le.getX() + 0.6, le.getY(), le.getZ() + 0.6);
         return !AbductorEntity.this.level().getEntitiesOfClass(LivingEntity.class, below, x -> x != null && AbductorEntity.this.isDull(x)).isEmpty();
      }

      private void spawnBeamParticles(Vec3 from, Vec3 to) {
         Vec3 delta = to.subtract(from);
         int steps = Mth.clamp((int)(delta.length() * 8.0), 6, 40);
         Vec3 step = delta.scale(1.0 / (double)steps);

         for (int i = 0; i < steps; i++) {
            Vec3 p = from.add(step.scale((double)i));
            AbductorEntity.this.level().addAlwaysVisibleParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0.0, 0.0, 0.0);
         }
      }
   }
}
