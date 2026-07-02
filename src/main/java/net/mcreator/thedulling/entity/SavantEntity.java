package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.SavantTelekinesisAttack;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.VfxWaveManager;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.mcreator.thedulling.procedures.SavantEntityDiesProcedure;
import net.mcreator.thedulling.world.EvolutionPointsManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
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

public class SavantEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(SavantEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(SavantEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(SavantEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private long lastSwing;
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private static final int AURA_RANGE = 32;
   private static final int MC_DURATION_TICKS = 600;
   private static final int MC_COOLDOWN_TICKS = 200;
   private int evoPointCooldown = 0;
   private int mcCooldown = 0;
   private static final String MC_UNTIL_TAG = "dulling_mc_until";
   private static final String MC_MARKER_TAG = "dulling_mc_goal";
   private static final TagKey<EntityType<?>> VEILED_IMMUNE_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "veiledimmune"));

   public SavantEntity(SpawnEntity packet, Level world) {
      this((EntityType<SavantEntity>)ThedullingModEntities.SAVANT.get(), world);
   }

   public SavantEntity(EntityType<SavantEntity> type, Level world) {
      super(type, world);
      this.xpReward = 90;
      this.setNoAi(false);
      this.setMaxUpStep(3.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "savantfinal1");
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
      this.goalSelector.addGoal(1, new SavantEntity.PsychicVolleyGoal(this, 1.15, 10.0, 22.0, 40.0));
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
      this.goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0));
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
   }

   public static boolean canBeMindControlled(LivingEntity e) {
      if (e == null) {
         return false;
      } else if (!e.isAlive()) {
         return false;
      } else if (e instanceof Player) {
         return false;
      } else if (!isNonDull(e)) {
         return false;
      } else {
         return e.getMaxHealth() > 40.0F ? false : e.getType() == null || !e.getType().is(VEILED_IMMUNE_TAG);
      }
   }

   public static boolean isNonDull(LivingEntity e) {
      if (ThedullingModAttributes.DULL != null && ThedullingModAttributes.DULL.get() != null) {
         return e.getAttributes() != null && e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
            : true;
      } else {
         return true;
      }
   }

   public static boolean isDullAlly(LivingEntity e) {
      return !isNonDull(e);
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "savant"));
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
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void die(DamageSource source) {
      super.die(source);
      SavantEntityDiesProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ());
   }

   public SpawnGroupData finalizeSpawn(
      ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData livingdata, @Nullable CompoundTag tag
   ) {
      return super.finalizeSpawn(world, difficulty, reason, livingdata, tag);
   }

   public void addAdditionalSaveData(CompoundTag c) {
      super.addAdditionalSaveData(c);
      c.putString("Texture", this.getTexture());
      c.putInt("mcCd", this.mcCooldown);
      c.putInt("evoPtCd", this.evoPointCooldown);
   }

   public void readAdditionalSaveData(CompoundTag c) {
      super.readAdditionalSaveData(c);
      if (c.contains("Texture")) {
         this.setTexture(c.getString("Texture"));
      }

      this.mcCooldown = c.getInt("mcCd");
      this.evoPointCooldown = c.getInt("evoPtCd");
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         if (this.level().dimension() == Level.OVERWORLD) {
            if (this.evoPointCooldown > 0) {
               this.evoPointCooldown--;
            } else if (this.level() instanceof ServerLevel sl) {
               if (EvolutionPointsManager.hasRemainingEvolutions(sl.getServer())) {
                  EvolutionPointsManager.addPoint(sl.getServer());
               }

               this.evoPointCooldown = 500 + this.random.nextInt(401);
            }
         }

         if (this.mcCooldown > 0) {
            this.mcCooldown--;
         }

         if (this.mcCooldown == 0) {
            boolean any = this.mindControlPulse();
            if (any) {
               this.level()
                  .playSound(
                     null,
                     this.blockPosition(),
                     (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "mindcontrol")),
                     SoundSource.HOSTILE,
                     2.0F,
                     1.0F
                  );
               this.mcCooldown = 200;
            }
         }

         if (this.level() instanceof ServerLevel sl) {
            SavantTelekinesisAttack.tickTargetPressure(sl, this);
         }

         this.refreshControlledMobsTargets();
      }
   }

   private void spawnMindControlVfx(ServerLevel server) {
      SimpleParticleType eye = (SimpleParticleType)ThedullingModParticleTypes.RIPPLE.get();
      double headY = this.getY() + (double)this.getBbHeight() + 0.1;
      server.sendParticles(eye, this.getX(), headY, this.getZ(), 18, 0.45, 0.25, 0.45, 0.0);
   }

   private boolean mindControlPulse() {
      List<LivingEntity> nearby = this.level()
         .getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(32.0), e -> e != this && canBeMindControlled(e));
      if (nearby.isEmpty()) {
         return false;
      } else {
         long now = this.level().getGameTime();
         long until = now + 600L;
         int controlledCount = 0;
         ArrayList<Mob> controlledMobs = new ArrayList<>();

         for (LivingEntity le : nearby) {
            if (le instanceof Mob) {
               Mob m = (Mob)le;
               controlledMobs.add(m);
               CompoundTag nbt = m.getPersistentData();
               nbt.putLong("dulling_mc_until", until);
               if (!nbt.getBoolean("dulling_mc_goal")) {
                  nbt.putBoolean("dulling_mc_goal", true);
                  m.targetSelector.addGoal(0, new SavantEntity.MindControlOverrideGoal(m));
               }

               m.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.MIND_CONTROLLED.get(), 600, 0, false, false, false));
               m.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.VEILCURSE.get(), 600, 0, false, false, false));
               m.setAggressive(true);
               this.forceRetargetToNearestNonDull(m);
               controlledCount++;
            }
         }

         if (controlledCount > 0 && this.level() instanceof ServerLevel server) {
            this.spawnMindControlVfx(server);
            SavantTelekinesisAttack.start(server, this, controlledMobs);
         }

         return controlledCount > 0;
      }
   }

   private void refreshControlledMobsTargets() {
      List<LivingEntity> nearby = this.level()
         .getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(36.0), e -> e.isAlive() && e instanceof Mob);
      long now = this.level().getGameTime();

      for (LivingEntity le : nearby) {
         Mob m = (Mob)le;
         long until = m.getPersistentData().getLong("dulling_mc_until");
         if (until > now) {
            if (!canBeMindControlled(m)) {
               m.getPersistentData().remove("dulling_mc_until");
               m.removeEffect((MobEffect)ThedullingModMobEffects.MIND_CONTROLLED.get());
               m.removeEffect((MobEffect)ThedullingModMobEffects.VEILCURSE.get());
               m.setTarget(null);
               m.setAggressive(false);
            } else {
               m.setAggressive(true);
               LivingEntity cur = m.getTarget();
               if (cur == null || !cur.isAlive() || !isNonDull(cur) || cur == m) {
                  this.forceRetargetToNearestNonDull(m);
               }
            }
         }
      }
   }

   private void forceRetargetToNearestNonDull(Mob m) {
      List<LivingEntity> options = m.level()
         .getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(32.0), e -> e.isAlive() && e != m && isNonDull(e));
      if (!options.isEmpty()) {
         LivingEntity pick = options.stream().min((a, b) -> Double.compare(a.distanceToSqr(m), b.distanceToSqr(m))).orElse(null);
         if (pick != null) {
            m.setTarget(pick);
            m.setLastHurtByMob(pick);
         }
      }
   }

   public EntityDimensions getDimensions(Pose p) {
      return super.getDimensions(p).scale(1.0F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.SAVANT.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder b = Mob.createMobAttributes();
      b = b.add(Attributes.MOVEMENT_SPEED, 0.25);
      b = b.add(Attributes.MAX_HEALTH, 145.0);
      b = b.add(Attributes.ARMOR, 9.0);
      b = b.add(Attributes.ATTACK_DAMAGE, 10.0);
      b = b.add(Attributes.FOLLOW_RANGE, 64.0);
      b = b.add(Attributes.KNOCKBACK_RESISTANCE, 100.0);
      return b.add(Attributes.ATTACK_KNOCKBACK, 5.0);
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

      if (this.swinging && this.lastSwing + 7L <= this.level().getGameTime()) {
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

   private static class MindControlOverrideGoal extends NearestAttackableTargetGoal<LivingEntity> {
      private final Mob host;

      MindControlOverrideGoal(final Mob mob) {
         super(mob, LivingEntity.class, 0, true, false, new Predicate<LivingEntity>() {
            public boolean test(LivingEntity e) {
               return e != mob && SavantEntity.isNonDull(e);
            }
         });
         this.host = mob;
      }

      private boolean isUnderControl() {
         long now = this.host.level().getGameTime();
         return this.host.getPersistentData().getLong("dulling_mc_until") > now;
      }

      public boolean canUse() {
         return this.isUnderControl() && SavantEntity.canBeMindControlled(this.host) && super.canUse();
      }

      public boolean canContinueToUse() {
         return this.isUnderControl() && SavantEntity.canBeMindControlled(this.host) && super.canContinueToUse();
      }
   }

   private static class PsychicVolleyGoal extends Goal {
      private final SavantEntity mob;
      private final double speed;
      private final double tooCloseDist;
      private final double tooFarDist;
      private final double maxShootDist;
      private int shootCooldownTicks = 0;

      PsychicVolleyGoal(SavantEntity mob, double speed, double tooCloseDist, double tooFarDist, double maxShootDist) {
         this.mob = mob;
         this.speed = speed;
         this.tooCloseDist = tooCloseDist;
         this.tooFarDist = tooFarDist;
         this.maxShootDist = maxShootDist;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public boolean canUse() {
         LivingEntity t = this.mob.getTarget();
         return t != null && t.isAlive();
      }

      public boolean canContinueToUse() {
         LivingEntity t = this.mob.getTarget();
         return t != null && t.isAlive();
      }

      public void start() {
         this.mob.getNavigation().stop();
         this.shootCooldownTicks = this.nextShotDelay();
      }

      public void stop() {
         this.mob.getNavigation().stop();
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double distSqr = this.mob.distanceToSqr(target);
            double tooCloseSqr = this.tooCloseDist * this.tooCloseDist;
            double tooFarSqr = this.tooFarDist * this.tooFarDist;
            if (distSqr < tooCloseSqr) {
               Vec3 away = this.mob.position().subtract(target.position());
               if (away.lengthSqr() < 1.0E-4) {
                  away = new Vec3(1.0, 0.0, 0.0);
               }

               away = away.normalize();
               double retreat = 8.0;
               double tx = this.mob.getX() + away.x * retreat;
               double tz = this.mob.getZ() + away.z * retreat;
               this.mob.getNavigation().moveTo(tx, this.mob.getY(), tz, this.speed);
            } else if (distSqr > tooFarSqr) {
               this.mob.getNavigation().moveTo(target, this.speed);
            } else {
               this.mob.getNavigation().stop();
            }

            if (this.shootCooldownTicks > 0) {
               this.shootCooldownTicks--;
            }

            if (this.shootCooldownTicks <= 0 && distSqr <= this.maxShootDist * this.maxShootDist) {
               if (!this.mob.level().isClientSide && this.mob.level() instanceof ServerLevel server) {
                  this.fireFanVolley(server, target);
               }

               this.shootCooldownTicks = this.nextShotDelay();
            }
         }
      }

      private int nextShotDelay() {
         return 50 + this.mob.getRandom().nextInt(21);
      }

      private void fireFanVolley(ServerLevel server, LivingEntity target) {
         this.mob.swing(InteractionHand.MAIN_HAND, true);
         Vec3 from = this.mob.getEyePosition();
         Vec3 to = target.getEyePosition();
         Vec3 baseDir = to.subtract(from);
         if (!(baseDir.lengthSqr() < 1.0E-4)) {
            baseDir = baseDir.normalize();
            VfxWaveManager.startAirWave(server, from, 10.0, 35);
            server.playSound(null, from.x, from.y, from.z, SoundEvents.HUSK_AMBIENT, SoundSource.HOSTILE, 1.0F, 0.6F + server.random.nextFloat() * 0.1F);
            int ringPoints = 24;
            double ringRadius = 2.0;

            for (int i = 0; i < 24; i++) {
               double angle = (Math.PI * 2) * (double)i / 24.0;
               double px = from.x + Math.cos(angle) * 2.0;
               double py = from.y;
               double pz = from.z + Math.sin(angle) * 2.0;
               double vx = Math.cos(angle) * 0.03;
               double vy = 0.0;
               double vz = Math.sin(angle) * 0.03;
               server.sendParticles(ParticleTypes.SQUID_INK, px, py, pz, 1, vx, vy, vz, 0.0);
            }

            float spreadDeg = 10.0F;
            this.shootOne(server, this.rotateYaw(baseDir, -spreadDeg));
            this.shootOne(server, baseDir);
            this.shootOne(server, this.rotateYaw(baseDir, spreadDeg));
         }
      }

      private Vec3 rotateYaw(Vec3 v, float degrees) {
         float rad = degrees * (float) (Math.PI / 180.0);
         float cos = Mth.cos(rad);
         float sin = Mth.sin(rad);
         return new Vec3(v.x * (double)cos - v.z * (double)sin, v.y, v.x * (double)sin + v.z * (double)cos);
      }

      private void shootOne(ServerLevel server, Vec3 dir) {
         TorturedSoulEntity proj = (TorturedSoulEntity)((EntityType)ThedullingModEntities.TORTURED_SOUL.get()).create(server);
         if (proj != null) {
            proj.setOwner(this.mob);
            proj.setPos(this.mob.getX(), this.mob.getEyeY() - 0.1, this.mob.getZ());
            proj.shoot(dir.x, dir.y, dir.z, 0.35F, 0.0F);
            server.addFreshEntity(proj);
         }
      }
   }
}
