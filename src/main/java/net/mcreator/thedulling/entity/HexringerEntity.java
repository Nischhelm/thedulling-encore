package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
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

public class HexringerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(HexringerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(HexringerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(HexringerEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private long lastSwing;
   public String animationprocedure = "empty";
   String prevAnim = "empty";
   private static final ResourceLocation DULL_ATTR_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "dull");
   private static final int HEX_COOLDOWN_TICKS = 140;
   private static final int TELEGRAPH_TICKS = 40;
   private static final int AURA_TICKS = 100;
   private static final float AURA_RADIUS = 2.0F;
   private static final int MAX_TARGETS_PER_CAST = 4;
   private long lastHexCastTime = -140L;
   private final List<HexringerEntity.ActiveHex> activeHexes = new ArrayList<>();
   private static final double HEX_SEARCH_RANGE = 16.0;

   private static Attribute getDullAttribute() {
      return (Attribute)ForgeRegistries.ATTRIBUTES.getValue(DULL_ATTR_ID);
   }

   private static boolean hasDullAttribute(LivingEntity e) {
      Attribute attr = getDullAttribute();
      if (attr == null) {
         return false;
      } else {
         AttributeInstance inst = e.getAttribute(attr);
         return inst != null && inst.getValue() > 0.0;
      }
   }

   private Predicate<LivingEntity> targetPredicateNonDull() {
      return entity -> {
         if (entity == null) {
            return false;
         } else if (entity == this) {
            return false;
         } else if (!entity.isAlive()) {
            return false;
         } else if (entity.getType() == this.getType()) {
            return false;
         } else if (NoTargetNamespaceData.isEntityBlocked(this.level(), entity)) {
            return false;
         } else {
            if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
               return false;
            }

            return !hasDullAttribute(entity);
         }
      };
   }

   public HexringerEntity(SpawnEntity packet, Level world) {
      this((EntityType<HexringerEntity>)ThedullingModEntities.HEXRINGER.get(), world);
   }

   public HexringerEntity(EntityType<HexringerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 90;
      this.setNoAi(false);
      this.setMaxUpStep(3.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "darkslateprotector1");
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
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, false) {
         protected double getAttackReachSqr(LivingEntity entity) {
            return 4.0;
         }
      });
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, this.targetPredicateNonDull()));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullgrowl"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullstomp")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.getDirectEntity() instanceof ThrownPotion || source.getDirectEntity() instanceof AreaEffectCloud) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putString("Texture", this.getTexture());
      tag.putLong("LastHex", this.lastHexCastTime);
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.contains("Texture")) {
         this.setTexture(tag.getString("Texture"));
      }

      if (tag.contains("LastHex")) {
         this.lastHexCastTime = tag.getLong("LastHex");
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         long now = this.level().getGameTime();
         this.tickActiveHexes(now);
         LivingEntity attackTarget = this.getTarget();
         if (attackTarget != null
            && this.getSensing().hasLineOfSight(attackTarget)
            && (double)this.distanceTo(attackTarget) <= 16.0
            && now - this.lastHexCastTime >= 140L) {
            this.castHexes(now);
         }
      }
   }

   private void castHexes(long now) {
      Level lvl = this.level();
      List<LivingEntity> candidates = lvl.getEntities(
         EntityTypeTest.forClass(LivingEntity.class),
         new AABB(this.getX(), this.getY(), this.getZ(), this.getX(), this.getY(), this.getZ()).inflate(16.0),
         this.targetPredicateNonDull()
      );
      candidates.sort(Comparator.comparingDouble(this::distanceToSqr));
      int count = Math.min(4, candidates.size());
      RandomSource rng = this.getRandom();

      for (int i = 0; i < count; i++) {
         LivingEntity t = candidates.get(i);
         double cx = t.getX();
         double cy = t.getY();
         double cz = t.getZ();

         HexringerEntity.HexType type = switch (rng.nextInt(4)) {
            case 0 -> HexringerEntity.HexType.WEAKNESS;
            case 1 -> HexringerEntity.HexType.SLOWNESS;
            case 2 -> HexringerEntity.HexType.ARMOR_CRUSH;
            default -> HexringerEntity.HexType.HERETIC;
         };
         this.spawnTelegraphRing(cx, cy + 0.05, cz, 2.0, 28);

         int color = switch (type) {
            case WEAKNESS -> 11141290;
            case SLOWNESS -> 6719743;
            case ARMOR_CRUSH -> 41120;
            case HERETIC -> 16750848;
         };
         this.activeHexes.add(new HexringerEntity.ActiveHex(type, cx, cy, cz, now, color));
      }

      this.lastHexCastTime = now;
   }

   private void spawnTelegraphRing(double cx, double cy, double cz, double radius, int points) {
      Level lvl = this.level();

      for (int i = 0; i < points; i++) {
         double a = (Math.PI * 2) * (double)i / (double)points;
         double x = cx + Math.cos(a) * radius;
         double z = cz + Math.sin(a) * radius;
         ((ServerLevel)lvl).sendParticles(ParticleTypes.END_ROD, x, cy, z, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }

   private void tickActiveHexes(long now) {
      if (!this.activeHexes.isEmpty()) {
         Iterator<HexringerEntity.ActiveHex> it = this.activeHexes.iterator();

         while (it.hasNext()) {
            HexringerEntity.ActiveHex hex = it.next();
            if (now == hex.cloudStartTime) {
               this.spawnVisualCloud(hex);
               this.playBell(hex);
            }

            if (now >= hex.cloudStartTime && now < hex.cloudEndTime) {
               this.applyHexEffects(hex);
            }

            if (now >= hex.cloudEndTime) {
               it.remove();
            }
         }
      }
   }

   private void spawnVisualCloud(HexringerEntity.ActiveHex hex) {
      if (this.level() instanceof ServerLevel sl) {
         AreaEffectCloud cloud = new AreaEffectCloud(sl, hex.x, hex.y + 0.05, hex.z);
         cloud.setOwner(this);
         cloud.setRadius(2.0F);
         cloud.setRadiusPerTick(0.0F);
         cloud.setDuration(100);
         cloud.setWaitTime(0);
         cloud.setFixedColor(hex.color);
         sl.addFreshEntity(cloud);
         hex.cloudUUID = cloud.getUUID();
      }
   }

   private void playBell(HexringerEntity.ActiveHex hex) {
      float pitch = 0.9F + this.getRandom().nextFloat() * 0.1F;
      this.level()
         .playSound(
            null,
            hex.x,
            hex.y,
            hex.z,
            (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "hexring")),
            SoundSource.HOSTILE,
            1.0F,
            pitch
         );
   }

   private void applyHexEffects(HexringerEntity.ActiveHex hex) {
      if (this.level() instanceof ServerLevel sl) {
         for (LivingEntity le : sl.getEntities(
            EntityTypeTest.forClass(LivingEntity.class),
            new AABB(hex.x - 2.0, hex.y - 1.0, hex.z - 2.0, hex.x + 2.0, hex.y + 2.0, hex.z + 2.0),
            this.targetPredicateNonDull()
         )) {
            switch (hex.type) {
               case WEAKNESS:
                  le.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, false, true, true));
                  break;
               case SLOWNESS:
                  le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0, false, true, true));
                  break;
               case ARMOR_CRUSH:
                  if (ThedullingModMobEffects.ARMOR_CRUSH.get() != null) {
                     le.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.ARMOR_CRUSH.get(), 100, 0, false, true, true));
                  }
                  break;
               case HERETIC:
                  if (ThedullingModMobEffects.HERETIC.get() != null) {
                     le.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.HERETIC.get(), 100, 0, false, true, true));
                  }
            }
         }
      }
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState event) {
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 5L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("attack"));
      } else {
         return PlayState.CONTINUE;
      }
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 4, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.HEXRINGER.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.3);
      builder = builder.add(Attributes.MAX_HEALTH, 50.0);
      builder = builder.add(Attributes.ARMOR, 6.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 7.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 24.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 2.0);
   }

   private static class ActiveHex {
      final HexringerEntity.HexType type;
      final double x;
      final double y;
      final double z;
      final long startGameTime;
      long cloudStartTime;
      long cloudEndTime;
      int color;
      UUID cloudUUID;

      ActiveHex(HexringerEntity.HexType type, double x, double y, double z, long now, int color) {
         this.type = type;
         this.x = x;
         this.y = y;
         this.z = z;
         this.startGameTime = now;
         this.cloudStartTime = now + 40L;
         this.cloudEndTime = this.cloudStartTime + 100L;
         this.color = color;
      }
   }

   private static enum HexType {
      WEAKNESS,
      SLOWNESS,
      ARMOR_CRUSH,
      HERETIC;
   }
}
