package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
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

public class GazeEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(GazeEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(GazeEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(GazeEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final double EYE_CONTACT_RANGE = 9.0;
   private static final double EYE_CONTACT_DOT = 0.985;
   private static final int EYE_CONTACT_TRIGGER_TICKS = 10;
   private static final int NORMAL_EYE_CONTACT_EFFECT_TICKS = 200;
   private static final int ENRAGED_EYE_CONTACT_EFFECT_TICKS = 300;
   private static final int EYE_CONTACT_REAPPLY_COOLDOWN_TICKS = 100;
   private final Map<UUID, Integer> eyeContactTicksByPlayer = new HashMap<>();
   private final Map<UUID, Integer> eyeContactCooldownByPlayer = new HashMap<>();
   private static final int NORMAL_SHOOT_INTERVAL_TICKS = 28;
   private static final int ENRAGED_SHOOT_INTERVAL_TICKS = 18;
   private static final double ENRAGED_STRAFE_HALF_SPAN = 2.0;
   private static final double ENRAGED_STRAFE_SPEED = 0.85;
   private static final double ENRAGED_STRAFE_PHASE_SPEED = 0.08;
   private static final double ENRAGED_STRAFE_MIN_DISTANCE = 5.0;
   private static final double ENRAGED_STRAFE_MAX_DISTANCE = 9.0;
   private static final double ENRAGED_STRAFE_TARGET_HEIGHT = 2.0;
   String prevAnim = "empty";

   public GazeEntity(SpawnEntity packet, Level world) {
      this((EntityType<GazeEntity>)ThedullingModEntities.GAZE.get(), world);
   }

   public GazeEntity(EntityType<GazeEntity> type, Level world) {
      super(type, world);
      this.xpReward = 45;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.moveControl = new FlyingMoveControl(this, 20, true);
      this.setNoGravity(true);
   }

   protected PathNavigation createNavigation(Level level) {
      FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
      nav.setCanOpenDoors(false);
      nav.setCanFloat(true);
      nav.setCanPassDoors(true);
      return nav;
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "gaze1");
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

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new FloatGoal(this));
      this.goalSelector.addGoal(2, new GazeEntity.GazeShootGoal(this));
      this.goalSelector.addGoal(5, new GazeEntity.GazeWanderGoal(this));
      this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 32.0F));
      this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
      this.targetSelector
         .addGoal(
            2,
            new NearestAttackableTargetGoal<>(
               this,
               LivingEntity.class,
               10,
               true,
               false,
               entity -> {
                  if (entity == null) {
                     return false;
                  } else if (entity.getType() == this.getType()) {
                     return false;
                  } else if (NoTargetNamespaceData.isEntityBlocked(this.level(), entity)) {
                     return false;
                  } else {
                     if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
                        return false;
                     }

                     return entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                        ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
                        : true;
                  }
               }
            )
         );
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
      if (!this.level().isClientSide) {
         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive() && target.getY() > this.getY() + 0.5 && this.getRandom().nextInt(100) == 0) {
            Vec3 velocity = this.getDeltaMovement();
            this.setDeltaMovement(velocity.x, velocity.y + 0.3, velocity.z);
         }

         Vec3 velocity = this.getDeltaMovement();
         if (velocity.y < 0.0) {
            this.setDeltaMovement(velocity.x, velocity.y * 0.6, velocity.z);
         }

         this.applyEyeContactDebuffs();
      }
   }

   private int currentEyeContactEffectTicks() {
      return EnragementManager.isEnraged(this) ? 300 : 200;
   }

   private int currentShootIntervalTicks() {
      return EnragementManager.isEnraged(this) ? 18 : 28;
   }

   private void applyEyeContactDebuffs() {
      Vec3 gazeHeadPoint = new Vec3(this.getX(), this.getY() + 1.4, this.getZ());
      this.tickEyeContactCooldowns();
      AABB box = this.getBoundingBox().inflate(9.0);
      List<Player> players = this.level().getEntitiesOfClass(Player.class, box);
      Set<UUID> seenThisTick = new HashSet<>();
      MobEffect nyctophobia = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "nyctophobia"));

      for (Player player : players) {
         UUID playerId = player.getUUID();
         seenThisTick.add(playerId);
         if (player.isAlive() && !player.isSpectator() && !player.isCreative()) {
            if (player.distanceToSqr(this) > 81.0) {
               this.eyeContactTicksByPlayer.remove(playerId);
            } else {
               Vec3 eye = player.getEyePosition();
               Vec3 look = player.getLookAngle().normalize();
               Vec3 toHead = gazeHeadPoint.subtract(eye);
               double dist = toHead.length();
               if (dist < 0.001) {
                  this.eyeContactTicksByPlayer.remove(playerId);
               } else if (!this.hasClearEyeContactRay(player, eye, gazeHeadPoint)) {
                  this.eyeContactTicksByPlayer.remove(playerId);
               } else {
                  Vec3 dir = toHead.scale(1.0 / dist);
                  double dot = look.dot(dir);
                  if (dot < 0.985) {
                     this.eyeContactTicksByPlayer.remove(playerId);
                  } else {
                     int contactTicks = this.eyeContactTicksByPlayer.getOrDefault(playerId, 0) + 1;
                     this.eyeContactTicksByPlayer.put(playerId, contactTicks);
                     if (contactTicks >= 10 && this.eyeContactCooldownByPlayer.getOrDefault(playerId, 0) <= 0) {
                        int effectDuration = this.currentEyeContactEffectTicks();
                        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, effectDuration, 0, false, true, true));
                        if (nyctophobia != null) {
                           player.addEffect(new MobEffectInstance(nyctophobia, effectDuration, 0, false, true, true));
                        }

                        this.spawnEyeContactSuccessParticles(gazeHeadPoint);
                        this.eyeContactCooldownByPlayer.put(playerId, 100);
                        this.eyeContactTicksByPlayer.put(playerId, 0);
                     }
                  }
               }
            }
         } else {
            this.eyeContactTicksByPlayer.remove(playerId);
         }
      }

      this.eyeContactTicksByPlayer.keySet().removeIf(uuid -> !seenThisTick.contains(uuid));
      this.eyeContactCooldownByPlayer.keySet().removeIf(uuid -> !seenThisTick.contains(uuid));
   }

   private void tickEyeContactCooldowns() {
      Iterator<Entry<UUID, Integer>> iterator = this.eyeContactCooldownByPlayer.entrySet().iterator();

      while (iterator.hasNext()) {
         Entry<UUID, Integer> entry = iterator.next();
         int next = entry.getValue() - 1;
         if (next <= 0) {
            iterator.remove();
         } else {
            entry.setValue(next);
         }
      }
   }

   private boolean hasClearEyeContactRay(Player player, Vec3 eyeStart, Vec3 gazeHeadPoint) {
      HitResult blockHit = this.level().clip(new ClipContext(eyeStart, gazeHeadPoint, Block.COLLIDER, Fluid.NONE, player));
      if (blockHit.getType() != Type.MISS) {
         double blockHitDistSqr = blockHit.getLocation().distanceToSqr(eyeStart);
         double gazeDistSqr = gazeHeadPoint.distanceToSqr(eyeStart);
         if (blockHitDistSqr + 0.04 < gazeDistSqr) {
            return false;
         }
      }

      Vec3 ray = gazeHeadPoint.subtract(eyeStart);
      AABB rayBox = player.getBoundingBox().expandTowards(ray).inflate(0.35);
      EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
         this.level(),
         player,
         eyeStart,
         gazeHeadPoint,
         rayBox,
         entity -> entity != null
               && entity != player
               && entity != this
               && entity.isAlive()
               && entity.isPickable()
               && !(entity instanceof Projectile)
               && !entity.isSpectator()
      );
      return entityHit == null;
   }

   private void spawnEyeContactSuccessParticles(Vec3 gazeHeadPoint) {
      if (this.level() instanceof ServerLevel serverLevel) {
         ParticleType<?> particleType = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "eye"));
         if (particleType instanceof SimpleParticleType eyeParticle) {
            serverLevel.sendParticles(eyeParticle, gazeHeadPoint.x, gazeHeadPoint.y, gazeHeadPoint.z, 10, 0.22, 0.16, 0.22, 0.025);
         }
      }
   }

   private void shootDullshot(LivingEntity target) {
      if (!this.level().isClientSide) {
         EntityType<?> projectileType = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullshot"));
         if (projectileType != null) {
            if (projectileType.create(this.level()) instanceof Projectile projectile) {
               if (projectile instanceof DullshotEntity dullshot) {
                  dullshot.setVariant(DullshotEntity.DullshotVariant.FIRE);
               }

               Vec3 from = new Vec3(this.getX(), this.getEyeY(), this.getZ());
               Vec3 to = target.getEyePosition().subtract(from);
               if (!(to.lengthSqr() < 1.0E-4)) {
                  Vec3 dir = to.normalize();
                  projectile.setOwner(this);
                  projectile.setPos(from.x, from.y, from.z);
                  projectile.shoot(dir.x, dir.y, dir.z, 1.2F, 0.0F);
                  this.level().addFreshEntity(projectile);
                  this.entityData.set(SHOOT, true);
               }
            }
         }
      }
   }

   private void handleEnragedCombatStrafe(LivingEntity target) {
      if (target != null && target.isAlive()) {
         Vec3 selfPos = this.position();
         Vec3 targetPos = target.position();
         Vec3 radial = selfPos.subtract(targetPos);
         radial = new Vec3(radial.x, 0.0, radial.z);
         if (radial.lengthSqr() < 1.0E-6) {
            Vec3 look = this.getLookAngle();
            radial = new Vec3(-look.x, 0.0, -look.z);
         }

         if (radial.lengthSqr() < 1.0E-6) {
            radial = new Vec3(1.0, 0.0, 0.0);
         }

         radial = radial.normalize();
         Vec3 side = new Vec3(-radial.z, 0.0, radial.x);
         double currentDistance = Math.sqrt(Math.max(0.001, this.distanceToSqr(target)));
         double desiredDistance = Mth.clamp(currentDistance, 5.0, 9.0);
         double phase = (double)(this.tickCount + this.getId() * 17) * 0.08;
         double sideOffset = Math.sin(phase) * 2.0;
         double desiredY = target.getY() + 2.0;
         desiredY = Mth.clamp(desiredY, (double)this.level().getMinBuildHeight() + 2.0, (double)this.level().getMaxBuildHeight() - 2.0);
         Vec3 desired = new Vec3(target.getX(), desiredY, target.getZ()).add(radial.scale(desiredDistance)).add(side.scale(sideOffset));
         this.getNavigation().moveTo(desired.x, desired.y, desired.z, 0.85);
      }
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullgrumble"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.GAZE.get(),
         net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.3);
      builder = builder.add(Attributes.FLYING_SPEED, 0.6);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 5.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      return builder.add(Attributes.FOLLOW_RANGE, 32.0);
   }

   private PlayState movementPredicate(AnimationState event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
   }

   private PlayState procedurePredicate(AnimationState event) {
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

   private static class GazeShootGoal extends Goal {
      private final GazeEntity mob;
      private int attackCooldown = 0;
      private int seeTime = 0;

      GazeShootGoal(GazeEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive();
      }

      public void start() {
         this.attackCooldown = 0;
         this.seeTime = 0;
      }

      public void stop() {
         this.mob.getNavigation().stop();
         this.seeTime = 0;
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            boolean canSee = this.mob.getSensing().hasLineOfSight(target);
            this.seeTime = canSee ? this.seeTime + 1 : this.seeTime - 1;
            boolean enraged = EnragementManager.isEnraged(this.mob);
            double distanceSqr = this.mob.distanceToSqr(target);
            if (enraged) {
               this.mob.handleEnragedCombatStrafe(target);
            } else if (distanceSqr < 4.0) {
               this.mob.getNavigation().stop();
            } else if (this.seeTime >= 5) {
               this.mob.getNavigation().moveTo(target, 1.0);
            }

            if (this.attackCooldown > 0) {
               this.attackCooldown--;
            }

            if (canSee && this.attackCooldown <= 0) {
               this.attackCooldown = this.mob.currentShootIntervalTicks();
               this.mob.shootDullshot(target);
            }
         } else {
            this.mob.setTarget(null);
         }
      }
   }

   private static class GazeWanderGoal extends Goal {
      private final GazeEntity mob;
      private int cooldown = 0;

      GazeWanderGoal(GazeEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         return this.mob.getTarget() == null;
      }

      public boolean canContinueToUse() {
         return this.mob.getTarget() == null;
      }

      public void start() {
         this.cooldown = 0;
      }

      public void stop() {
         this.mob.getNavigation().stop();
      }

      public void tick() {
         if (this.cooldown-- <= 0) {
            this.cooldown = 20 + this.mob.getRandom().nextInt(30);
            RandomSource random = this.mob.getRandom();
            double dx = this.mob.getX() + (random.nextDouble() * 2.0 - 1.0) * 8.0;
            double dy = this.mob.getY() + (random.nextDouble() * 2.0 - 1.0) * 4.0;
            double dz = this.mob.getZ() + (random.nextDouble() * 2.0 - 1.0) * 8.0;
            dy = Mth.clamp(dy, (double)(this.mob.level().getMinBuildHeight() + 2), (double)(this.mob.level().getMaxBuildHeight() - 2));
            this.mob.getNavigation().moveTo(dx, dy, dz, 1.0);
         }
      }
   }
}
