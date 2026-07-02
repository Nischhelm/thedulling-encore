package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.mcreator.thedulling.CursebringerBeamVfxManager;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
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

public class SummonerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(SummonerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(SummonerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(SummonerEntity.class, EntityDataSerializers.STRING);
   private static final int NULL_AURA_RADIUS = 16;
   private static final int NORMAL_POTION_STEAL_COOLDOWN_TICKS = 100;
   private static final int ENRAGED_POTION_STEAL_COOLDOWN_TICKS = 50;
   private static final int NORMAL_MAX_MINIONS = 2;
   private static final int ENRAGED_MAX_MINIONS = 4;
   private static final int NORMAL_SUMMON_CD_TICKS = 400;
   private static final int ENRAGED_SUMMON_CD_TICKS = 200;
   private static final int MINION_BUFF_TICKS = 600;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private boolean swinging;
   private long lastSwing;
   private long nextNullAuraTick = 0L;
   private long nextSummonTick = 0L;
   private UUID minion1 = null;
   private UUID minion2 = null;
   private UUID minion3 = null;
   private UUID minion4 = null;

   public SummonerEntity(SpawnEntity packet, Level world) {
      this((EntityType<SummonerEntity>)ThedullingModEntities.SUMMONER.get(), world);
   }

   public SummonerEntity(EntityType<SummonerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(1.9F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "summonerfinal");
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
         protected double getAttackReachSqr(LivingEntity e) {
            return 4.0;
         }
      });
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.targetSelector
         .addGoal(
            4,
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
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(6, new FloatGoal(this));
   }

   private boolean isDull(Entity e) {
      if (e == null) {
         return false;
      } else if (e.getTags().contains("dull")) {
         return true;
      } else {
         if (e instanceof LivingEntity le) {
            try {
               AttributeInstance inst = le.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
               return inst != null && inst.getValue() > 0.0;
            } catch (Throwable var4) {
            }
         }

         return false;
      }
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullmoan"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.amethyst_block.chime")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public boolean doHurtTarget(Entity entity) {
      boolean hit = super.doHurtTarget(entity);
      if (hit && !this.level().isClientSide && entity instanceof LivingEntity le) {
         MobEffectInstance veilcurse = new MobEffectInstance((MobEffect)ThedullingModMobEffects.VEILCURSE.get(), 200, 0, false, true, true);
         le.addEffect(veilcurse);
      }

      return hit;
   }

   public void die(DamageSource source) {
      super.die(source);
   }

   public SpawnGroupData finalizeSpawn(
      ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData livingdata, @Nullable CompoundTag tag
   ) {
      return super.finalizeSpawn(world, difficulty, reason, livingdata, tag);
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      if (this.minion1 != null) {
         compound.putUUID("Minion1", this.minion1);
      }

      if (this.minion2 != null) {
         compound.putUUID("Minion2", this.minion2);
      }

      if (this.minion3 != null) {
         compound.putUUID("Minion3", this.minion3);
      }

      if (this.minion4 != null) {
         compound.putUUID("Minion4", this.minion4);
      }

      compound.putLong("NextSummon", this.nextSummonTick);
      compound.putLong("NextNullAura", this.nextNullAuraTick);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.hasUUID("Minion1")) {
         this.minion1 = compound.getUUID("Minion1");
      }

      if (compound.hasUUID("Minion2")) {
         this.minion2 = compound.getUUID("Minion2");
      }

      if (compound.hasUUID("Minion3")) {
         this.minion3 = compound.getUUID("Minion3");
      }

      if (compound.hasUUID("Minion4")) {
         this.minion4 = compound.getUUID("Minion4");
      }

      this.nextSummonTick = compound.getLong("NextSummon");
      this.nextNullAuraTick = compound.getLong("NextNullAura");
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         if (this.level() instanceof ServerLevel server) {
            long now = this.level().getGameTime();
            if (now >= this.nextNullAuraTick) {
               this.nextNullAuraTick = now + (long)this.currentPotionStealCooldown();
               this.tryPotionEffectPulse(server);
            }

            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive() && !this.isDull(target)) {
               int alive = this.countAliveMinions(server);
               int maxMinions = this.currentMaxMinions();
               if (alive < maxMinions && now >= this.nextSummonTick) {
                  int toSpawn = maxMinions - alive;
                  this.spawnShamblers(server, target, toSpawn);
                  this.nextSummonTick = now + (long)this.currentSummonCooldown();
               } else {
                  this.retargetMinions(server, target);
               }
            }
         }
      }
   }

   private int currentPotionStealCooldown() {
      return EnragementManager.isEnraged(this) ? 50 : 100;
   }

   private int currentMaxMinions() {
      return EnragementManager.isEnraged(this) ? 4 : 2;
   }

   private int currentSummonCooldown() {
      return EnragementManager.isEnraged(this) ? 200 : 400;
   }

   private boolean isValidSummonerEnemy(LivingEntity e) {
      if (e == null) {
         return false;
      } else if (!e.isAlive()) {
         return false;
      } else if (e == this) {
         return false;
      } else if (this.isDull(e)) {
         return false;
      } else if (!this.isNonCreativePlayer(e)) {
         return false;
      } else if (NoTargetNamespaceData.isEntityBlocked(this.level(), e)) {
         return false;
      } else {
         if (e instanceof Mob m && VeilMindControl.isVeiled(m)) {
            return false;
         }

         return true;
      }
   }

   private LivingEntity findNearbyDullAllyForEffect(ServerLevel server, MobEffect effect) {
      AABB box = this.getBoundingBox().inflate(16.0);
      List<LivingEntity> allies = server.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != this && this.isDull(e));
      if (allies.isEmpty()) {
         return null;
      } else {
         LivingEntity noDuplicate = allies.stream()
            .filter(e -> !e.hasEffect(effect))
            .min((a, b) -> Double.compare(this.distanceToSqr(a), this.distanceToSqr(b)))
            .orElse(null);
         return noDuplicate != null ? noDuplicate : allies.stream().min((a, b) -> Double.compare(this.distanceToSqr(a), this.distanceToSqr(b))).orElse(null);
      }
   }

   private boolean transferHarmfulEffectsToNearbyEnemies(ServerLevel server) {
      List<MobEffectInstance> harmfulEffects = new ArrayList<>();

      for (MobEffectInstance eff : this.getActiveEffects()) {
         if (eff.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
            harmfulEffects.add(eff);
         }
      }

      if (harmfulEffects.isEmpty()) {
         return false;
      } else {
         AABB box = this.getBoundingBox().inflate(16.0);
         List<LivingEntity> enemies = server.getEntitiesOfClass(LivingEntity.class, box, this::isValidSummonerEnemy);
         if (enemies.isEmpty()) {
            return false;
         } else {
            for (MobEffectInstance effx : harmfulEffects) {
               for (LivingEntity enemy : enemies) {
                  enemy.addEffect(new MobEffectInstance(effx.getEffect(), Math.max(40, effx.getDuration()), effx.getAmplifier(), false, true, true));
               }

               this.removeEffect(effx.getEffect());
            }

            this.playNegativeTransferVfxSfx(server, enemies.get(0));
            return true;
         }
      }
   }

   private void playStealVfxSfx(ServerLevel server, LivingEntity victim, LivingEntity recipient) {
      CursebringerBeamVfxManager.fireBeam(server, victim, this, 6);
      LivingEntity sparkleTarget = (LivingEntity)(recipient == null ? this : recipient);
      server.sendParticles(ParticleTypes.HAPPY_VILLAGER, sparkleTarget.getX(), sparkleTarget.getY() + 1.0, sparkleTarget.getZ(), 8, 0.5, 0.6, 0.5, 0.0);
      server.playSound(
         null,
         this.blockPosition(),
         (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "stolen1")),
         SoundSource.HOSTILE,
         2.0F,
         0.5F
      );
   }

   private void playNegativeTransferVfxSfx(ServerLevel server, LivingEntity victim) {
      CursebringerBeamVfxManager.fireBeam(server, this, victim, 6);
      server.sendParticles(ParticleTypes.WITCH, victim.getX(), victim.getY() + (double)victim.getBbHeight() * 0.5, victim.getZ(), 8, 0.35, 0.35, 0.35, 0.02);
      server.playSound(null, this.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.HOSTILE, 1.0F, 0.75F);
   }

   private void tryStealPositiveEffect(ServerLevel server) {
      AABB box = this.getBoundingBox().inflate(16.0);
      List<LivingEntity> list = server.getEntitiesOfClass(LivingEntity.class, box, e -> this.isValidSummonerEnemy(e) && this.hasBeneficialEffect(e));
      if (!list.isEmpty()) {
         LivingEntity victim = list.stream().min((a, b) -> Double.compare(this.distanceToSqr(a), this.distanceToSqr(b))).orElse(null);
         if (victim != null) {
            for (MobEffectInstance eff : new ArrayList<>(victim.getActiveEffects())) {
               if (eff.getEffect().isBeneficial()) {
                  MobEffect effect = eff.getEffect();
                  int duration = Math.max(40, eff.getDuration());
                  int amplifier = eff.getAmplifier();
                  LivingEntity recipient;
                  if (!this.hasEffect(effect)) {
                     recipient = this;
                  } else {
                     recipient = this.findNearbyDullAllyForEffect(server, effect);
                  }

                  if (recipient != null) {
                     victim.removeEffect(effect);
                     recipient.addEffect(new MobEffectInstance(effect, duration, amplifier, false, true, true));
                     this.playStealVfxSfx(server, victim, recipient);
                     return;
                  }
               }
            }
         }
      }
   }

   private void tryPotionEffectPulse(ServerLevel server) {
      this.transferHarmfulEffectsToNearbyEnemies(server);
      this.tryStealPositiveEffect(server);
   }

   private boolean isNonCreativePlayer(LivingEntity e) {
      return !(e instanceof Player p) ? true : !p.isCreative() && !p.isSpectator();
   }

   private boolean hasBeneficialEffect(LivingEntity e) {
      for (MobEffectInstance eff : e.getActiveEffects()) {
         if (eff.getEffect().isBeneficial()) {
            return true;
         }
      }

      return false;
   }

   private boolean hasStealableBeneficialEffect(LivingEntity e) {
      for (MobEffectInstance eff : e.getActiveEffects()) {
         if (eff.getEffect().isBeneficial() && !this.hasEffect(eff.getEffect())) {
            return true;
         }
      }

      return false;
   }

   private void playStealVfxSfx(ServerLevel server, LivingEntity victim) {
      Vec3 from = victim.getEyePosition(1.0F);
      Vec3 to = this.getEyePosition(1.0F);
      Vec3 delta = to.subtract(from);
      double dist = delta.length();
      if (dist < 0.001) {
         dist = 0.001;
      }

      Vec3 step = delta.scale(1.0 / (dist * 4.0));
      int steps = (int)Math.ceil(dist * 4.0);
      Vec3 p = from;

      for (int i = 0; i <= steps; i++) {
         server.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
         p = p.add(step);
      }

      server.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.0, this.getZ(), 14, 0.5, 0.6, 0.5, 0.0);
      server.playSound(null, this.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.HOSTILE, 1.0F, 1.0F);
   }

   private int countAliveMinions(ServerLevel server) {
      int count = 0;
      this.minion1 = this.validateMinion(server, this.minion1);
      this.minion2 = this.validateMinion(server, this.minion2);
      this.minion3 = this.validateMinion(server, this.minion3);
      this.minion4 = this.validateMinion(server, this.minion4);
      if (this.minion1 != null) {
         count++;
      }

      if (this.minion2 != null) {
         count++;
      }

      if (this.minion3 != null) {
         count++;
      }

      if (this.minion4 != null) {
         count++;
      }

      return count;
   }

   private UUID validateMinion(ServerLevel server, UUID uuid) {
      if (uuid == null) {
         return null;
      } else {
         if (server.getEntity(uuid) instanceof LivingEntity living && living.isAlive()) {
            return uuid;
         }

         return null;
      }
   }

   private void retargetMinions(ServerLevel server, LivingEntity target) {
      this.retargetMinion(server, this.minion1, target);
      this.retargetMinion(server, this.minion2, target);
      this.retargetMinion(server, this.minion3, target);
      this.retargetMinion(server, this.minion4, target);
   }

   private void retargetMinion(ServerLevel server, UUID uuid, LivingEntity target) {
      if (uuid != null) {
         if (server.getEntity(uuid) instanceof Mob mob && mob.isAlive()) {
            mob.setTarget(target);
         }
      }
   }

   private void spawnShamblers(ServerLevel server, LivingEntity target, int count) {
      boolean enragedSummoner = EnragementManager.isEnraged(this);

      for (int i = 0; i < count; i++) {
         EntityType<?> type = (EntityType<?>)ThedullingModEntities.SHAMBLER.get();
         if (type == null) {
            return;
         }

         BlockPos pos = this.pickNearOpenPos(server, this.blockPosition(), 1, 3);
         if (pos == null) {
            pos = this.blockPosition();
         }

         Entity entity = type.create(server);
         if (entity == null) {
            return;
         }

         entity.moveTo((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, this.getYRot(), 0.0F);
         if (server.addFreshEntity(entity)) {
            entity.addTag("dull");
            if (entity instanceof LivingEntity living) {
               try {
                  AttributeInstance inst = living.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
                  if (inst != null && inst.getBaseValue() <= 0.0) {
                     inst.setBaseValue(1.0);
                  }
               } catch (Throwable var11) {
               }

               living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0, false, true, true));
               living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 0, false, true, true));
               if (enragedSummoner) {
                  EnragementManager.start(living);
               }
            }

            if (entity instanceof Mob mob) {
               mob.setTarget(target);
            }

            this.assignMinionSlot(entity.getUUID());
         }
      }
   }

   private void assignMinionSlot(UUID uuid) {
      if (this.minion1 == null) {
         this.minion1 = uuid;
      } else if (this.minion2 == null) {
         this.minion2 = uuid;
      } else if (this.minion3 == null) {
         this.minion3 = uuid;
      } else if (this.minion4 == null) {
         this.minion4 = uuid;
      } else {
         this.minion4 = uuid;
      }
   }

   private BlockPos pickNearOpenPos(ServerLevel server, BlockPos origin, int minR, int maxR) {
      RandomSource rand = this.getRandom();

      for (int tries = 0; tries < 10; tries++) {
         double angle = rand.nextDouble() * Math.PI * 2.0;
         int radius = minR + rand.nextInt(Math.max(1, maxR - minR + 1));
         int x = origin.getX() + (int)Math.round(Math.cos(angle) * (double)radius);
         int z = origin.getZ() + (int)Math.round(Math.sin(angle) * (double)radius);
         BlockPos surface = server.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
         BlockPos head = surface.above();
         if (server.getBlockState(surface).isAir() && server.getBlockState(head).isAir()) {
            return surface;
         }
      }

      return null;
   }

   public EntityDimensions getDimensions(Pose p) {
      return super.getDimensions(p).scale(1.5F);
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.SUMMONER.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.24);
      builder = builder.add(Attributes.MAX_HEALTH, 60.0);
      builder = builder.add(Attributes.ARMOR, 11.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 7.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 24.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 0.2);
   }

   private PlayState movementPredicate(AnimationState<?> event) {
      if (this.animationprocedure.equals("empty")) {
         return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState<?> event) {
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 4, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
