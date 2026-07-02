package net.mcreator.thedulling.entity;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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

public class VeilEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(VeilEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(VeilEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(VeilEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final int DULLSHOT_MIN_CD = 30;
   private static final int DULLSHOT_MAX_CD = 50;
   private int dullshotCooldown = 0;
   private boolean sentTargetReminder = false;
   private int allyTargetCheckCooldown = 0;
   private boolean clearedAllyTargetOnce = false;
   private boolean didRecycleCheck = false;
   private static final String HOST_HAD_TARGET_GOALS_TAG = "dulling_veil_had_target_goals";
   private static final TagKey<EntityType<?>> VEILED_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "veiledimmune"));
   private static final String[] SPECIAL_RECYCLE_KEYWORDS = new String[0];
   private static final Supplier<EntityType<? extends Entity>>[] SPECIAL_RECYCLE_REPLACEMENTS = new Supplier[0];
   private int ticksWithoutHost = 0;
   private boolean forwardingDamage = false;
   @Nullable
   private UUID latchedHostUuid = null;
   private static final String HOST_VEIL_UUID_TAG = "dulling_veil_uuid";
   private static final String HOST_VEIL_LOCK_UNTIL_TAG = "dulling_veil_lock_until";
   String prevAnim = "empty";

   public VeilEntity(SpawnEntity packet, Level world) {
      this((EntityType<VeilEntity>)ThedullingModEntities.VEIL.get(), world);
   }

   public VeilEntity(EntityType<VeilEntity> type, Level world) {
      super(type, world);
      this.xpReward = 10;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "veil1");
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
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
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

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      if (this.latchedHostUuid != null) {
         compound.putUUID("LatchedHost", this.latchedHostUuid);
      }
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.hasUUID("LatchedHost")) {
         this.latchedHostUuid = compound.getUUID("LatchedHost");
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.level().isClientSide && !this.forwardingDamage) {
         LivingEntity host = this.getLatchedHost();
         if (host != null && host.isAlive()) {
            try {
               this.forwardingDamage = true;
               host.hurt(source, amount);
            } finally {
               this.forwardingDamage = false;
            }
         }
      }

      return super.hurt(source, amount);
   }

   @Nullable
   private LivingEntity getLatchedHost() {
      if (this.latchedHostUuid == null) {
         return null;
      } else if (this.level() instanceof ServerLevel server) {
         return server.getEntity(this.latchedHostUuid) instanceof LivingEntity le ? le : null;
      } else {
         return null;
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         if (this.level() instanceof ServerLevel sl) {
            if (this.latchedHostUuid != null) {
               LivingEntity host = this.getLatchedHost();
               if (host != null && host.isAlive()) {
                  if (!this.sentTargetReminder) {
                     this.sentTargetReminder = true;
                     this.remindAlliesToDropHostTarget(host);
                  }

                  if (host instanceof Mob m) {
                     if (this.allyTargetCheckCooldown > 0) {
                        this.allyTargetCheckCooldown--;
                     } else {
                        this.allyTargetCheckCooldown = 10;
                        LivingEntity ht = m.getTarget();
                        if (ht != null && ht.isAlive() && isDullingAllyEntity(ht)) {
                           if (this.clearedAllyTargetOnce) {
                              this.spawnReplacementAndDeleteHost(m, (EntityType<? extends Entity>)ThedullingModEntities.SHAMBLER.get());
                              return;
                           }

                           this.clearedAllyTargetOnce = true;
                           m.setTarget(null);
                           m.setAggressive(false);
                           m.getNavigation().stop();
                        }
                     }
                  }

                  if (!this.didRecycleCheck && host instanceof Mob mx) {
                     this.didRecycleCheck = true;
                     EntityType<? extends Entity> special = getSpecialRecycleReplacement(mx);
                     if (special != null) {
                        this.spawnReplacementAndDeleteHost(mx, special);
                        return;
                     }
                  }

                  double attachY = host.getY() + (double)host.getBbHeight() * 0.75;
                  this.setPos(host.getX(), attachY, host.getZ());
                  this.setDeltaMovement(0.0, 0.0, 0.0);
                  this.fallDistance = 0.0F;
                  this.setYRot(host.getYRot());
                  this.setXRot(0.0F);
                  this.setNoGravity(true);
                  this.noPhysics = true;
                  if (host instanceof Mob mxx) {
                     long now = mxx.level().getGameTime();
                     CompoundTag pd = mxx.getPersistentData();
                     if (pd.hasUUID("dulling_veil_uuid") && !this.getUUID().equals(pd.getUUID("dulling_veil_uuid"))) {
                        this.discard();
                        return;
                     }

                     pd.putUUID("dulling_veil_uuid", this.getUUID());
                     pd.putLong("dulling_veil_lock_until", now + 20L);
                     pd.putLong("dulling_veil_until", now + 20L);
                  }

                  this.ticksWithoutHost = 0;
                  this.tickDullshotSupportFire(sl, host);
               } else {
                  this.discard();
               }
            } else {
               LivingEntity host = this.findNearestHost();
               if (host != null) {
                  this.latchedHostUuid = host.getUUID();
                  this.dullshotCooldown = 30 + this.random.nextInt(21);
                  if (host instanceof Mob mxx) {
                     long now = mxx.level().getGameTime();
                     CompoundTag pd = mxx.getPersistentData();
                     pd.putBoolean("dulling_veil_had_target_goals", hadAnyTargetGoalsBeforeVeil(mxx));
                     pd.putUUID("dulling_veil_uuid", this.getUUID());
                     pd.putLong("dulling_veil_lock_until", now + 20L);
                     pd.putLong("dulling_veil_until", now + 20L);
                  }

                  double attachY = host.getY() + (double)host.getBbHeight() * 0.75;
                  this.teleportTo(host.getX(), attachY, host.getZ());
                  this.setNoGravity(true);
                  this.noPhysics = true;
                  this.ticksWithoutHost = 0;
               } else {
                  this.ticksWithoutHost++;
                  if (this.ticksWithoutHost >= 20) {
                     this.discard();
                  }
               }
            }
         }
      }
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.1F);
   }

   public static void init() {
   }

   private void tickDullshotSupportFire(ServerLevel sl, LivingEntity host) {
      if (host != null && host.isAlive()) {
         if (this.dullshotCooldown > 0) {
            this.dullshotCooldown--;
         } else if (host instanceof Mob m) {
            LivingEntity target = m.getTarget();
            if (target != null && target.isAlive()) {
               if (!isDullingAllyEntity(target)) {
                  if (target != host) {
                     Vec3 origin = this.getEyePosition();
                     Vec3 aim = target.getEyePosition();
                     Vec3 dir = aim.subtract(origin);
                     if (!(dir.lengthSqr() < 1.0E-6)) {
                        dir = dir.normalize();
                        Vec3 muzzle = computeMuzzleOutsideHost(host, origin, dir);
                        EntityType<DullshotEntity> type = ThedullingModEntities.DULLSHOT.get();
                        Projectile proj = type.create(sl);
                        if (proj != null) {
                           proj.setOwner(this);
                           proj.setPos(muzzle.x, muzzle.y, muzzle.z);
                           float velocity = 1.7F;
                           float inaccuracy = 0.5F;
                           proj.shoot(dir.x, dir.y, dir.z, velocity, inaccuracy);
                           sl.addFreshEntity(proj);
                           this.dullshotCooldown = 30 + this.random.nextInt(21);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static Vec3 computeMuzzleOutsideHost(LivingEntity host, Vec3 origin, Vec3 dirUnit) {
      AABB box = host.getBoundingBox().inflate(0.25);
      if (!box.contains(origin.x, origin.y, origin.z)) {
         return origin;
      } else {
         double tExit = rayExitDistance(origin, dirUnit, box);
         return tExit <= 0.0 ? origin : origin.add(dirUnit.scale(tExit + 0.15));
      }
   }

   private static double rayExitDistance(Vec3 o, Vec3 d, AABB b) {
      double tMin = Double.NEGATIVE_INFINITY;
      double tMax = Double.POSITIVE_INFINITY;
      if (Math.abs(d.x) < 1.0E-9) {
         if (o.x < b.minX || o.x > b.maxX) {
            return -1.0;
         }
      } else {
         double inv = 1.0 / d.x;
         double t1 = (b.minX - o.x) * inv;
         double t2 = (b.maxX - o.x) * inv;
         if (t1 > t2) {
            double tmp = t1;
            t1 = t2;
            t2 = tmp;
         }

         tMin = Math.max(tMin, t1);
         tMax = Math.min(tMax, t2);
      }

      if (Math.abs(d.y) < 1.0E-9) {
         if (o.y < b.minY || o.y > b.maxY) {
            return -1.0;
         }
      } else {
         double inv = 1.0 / d.y;
         double t1 = (b.minY - o.y) * inv;
         double t2 = (b.maxY - o.y) * inv;
         if (t1 > t2) {
            double tmp = t1;
            t1 = t2;
            t2 = tmp;
         }

         tMin = Math.max(tMin, t1);
         tMax = Math.min(tMax, t2);
      }

      if (Math.abs(d.z) < 1.0E-9) {
         if (o.z < b.minZ || o.z > b.maxZ) {
            return -1.0;
         }
      } else {
         double inv = 1.0 / d.z;
         double t1 = (b.minZ - o.z) * inv;
         double t2 = (b.maxZ - o.z) * inv;
         if (t1 > t2) {
            double tmp = t1;
            t1 = t2;
            t2 = tmp;
         }

         tMin = Math.max(tMin, t1);
         tMax = Math.min(tMax, t2);
      }

      return tMax < Math.max(0.0, tMin) ? -1.0 : tMax;
   }

   private static boolean isDullingAllyEntity(LivingEntity e) {
      if (e == null) {
         return false;
      } else if (e instanceof VeilEntity) {
         return true;
      } else {
         if (e instanceof Mob m && VeilMindControl.isVeiled(m)) {
            return true;
         }

         return ThedullingModAttributes.DULL != null
               && ThedullingModAttributes.DULL.get() != null
               && e.getAttributes() != null
               && e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
            : false;
      }
   }

   private void remindAlliesToDropHostTarget(LivingEntity host) {
      if (!this.level().isClientSide) {
         if (host != null && host.isAlive()) {
            double range = 48.0;
            AABB box = host.getBoundingBox().inflate(range);

            for (Mob m : this.level()
               .getEntitiesOfClass(Mob.class, box, mx -> mx != null && mx.isAlive() && mx != host && mx != this && mx.getTarget() == host)) {
               if (isDullingAllyEntity(m)) {
                  m.setTarget(null);
                  m.setAggressive(false);
                  m.getNavigation().stop();
               }
            }
         }
      }
   }

   private static boolean isNonDull(LivingEntity e) {
      if (ThedullingModAttributes.DULL != null && ThedullingModAttributes.DULL.get() != null) {
         return e.getAttributes() != null && e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
            : true;
      } else {
         return true;
      }
   }

   private LivingEntity findNearestHost() {
      double range = this.getAttributeValue(Attributes.FOLLOW_RANGE);
      AABB box = this.getBoundingBox().inflate(range);
      long now = this.level().getGameTime();
      List<LivingEntity> list = this.level().getEntitiesOfClass(LivingEntity.class, box, e -> {
         if (!e.isAlive()) {
            return false;
         } else if (e == this) {
            return false;
         } else if (e instanceof Player) {
            return false;
         } else if (e instanceof VeilEntity) {
            return false;
         } else if (!isNonDull(e)) {
            return false;
         } else if (e.getType().is(VEILED_IMMUNE)) {
            return false;
         } else {
            if (e instanceof Mob m && m.getPersistentData().hasUUID("dulling_veil_uuid") && m.getPersistentData().getLong("dulling_veil_lock_until") > now) {
               return false;
            }

            float maxHp = e.getMaxHealth();
            return maxHp <= 10.0F ? false : !(e.getHealth() >= maxHp * 0.5F);
         }
      });
      return list.isEmpty() ? null : list.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(this))).orElse(null);
   }

   private static boolean hadAnyTargetGoalsBeforeVeil(Mob host) {
      for (WrappedGoal wrapped : host.targetSelector.getAvailableGoals()) {
         Goal g = wrapped.getGoal();
         if (g instanceof TargetGoal) {
            return true;
         }
      }

      return false;
   }

   @Nullable
   private static EntityType<? extends Entity> getSpecialRecycleReplacement(Entity host) {
      ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(host.getType());
      if (key == null) {
         return null;
      } else {
         String id = key.toString().toLowerCase(Locale.ROOT);
         int n = Math.min(SPECIAL_RECYCLE_KEYWORDS.length, SPECIAL_RECYCLE_REPLACEMENTS.length);

         for (int i = 0; i < n; i++) {
            String kw = SPECIAL_RECYCLE_KEYWORDS[i];
            if (kw != null && !kw.isEmpty() && id.contains(kw.toLowerCase(Locale.ROOT))) {
               return SPECIAL_RECYCLE_REPLACEMENTS[i].get();
            }
         }

         return null;
      }
   }

   private void spawnReplacementAndDeleteHost(Mob host, EntityType<? extends Entity> replacementType) {
      if (!this.level().isClientSide) {
         if (this.level() instanceof ServerLevel serverLevel) {
            double var13 = host.getX();
            double y = host.getY();
            double z = host.getZ();
            float yaw = host.getYRot();
            this.discard();
            host.discard();
            Entity spawned = replacementType.create(serverLevel);
            if (spawned != null) {
               spawned.moveTo(var13, y, z, yaw, 0.0F);
               if (spawned instanceof Mob m) {
                  m.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
               }

               serverLevel.addFreshEntity(spawned);
            }
         }
      }
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 10.0);
      builder = builder.add(Attributes.ARMOR, 0.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 100.0);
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

   public void die(DamageSource source) {
      if (!this.level().isClientSide) {
         LivingEntity host = this.getLatchedHost();
         if (host != null && host.isAlive()) {
            this.setHealth(this.getMaxHealth());
            this.deathTime = 0;
         } else {
            this.discard();
         }
      } else {
         super.die(source);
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
}
