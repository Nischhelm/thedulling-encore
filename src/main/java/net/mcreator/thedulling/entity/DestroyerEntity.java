package net.mcreator.thedulling.entity;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.function.Predicate;
import net.mcreator.thedulling.BurrowCoordinator;
import net.mcreator.thedulling.BurrowTunnelMapper;
import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.EnragementAttributeHelper;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.ThroughWallsNearestTargetGoal;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.mcreator.thedulling.world.VanityRumbleManager;
import net.mcreator.thedulling.world.VanityWaveManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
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

public class DestroyerEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DestroyerEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DestroyerEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DestroyerEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final int NORMAL_ATTACK_MIN_CD = 80;
   private static final int NORMAL_ATTACK_MAX_CD = 120;
   private static final int ENRAGED_ATTACK_MIN_CD = 50;
   private static final int ENRAGED_ATTACK_MAX_CD = 70;
   private static final float ENRAGED_CHARGE_CHANCE = 0.75F;
   private static final int ENRAGED_ROCK_FAN_MIN_CD = 25;
   private static final int ENRAGED_ROCK_FAN_MAX_CD = 35;
   private static final double ENRAGED_ROCK_FAN_HALF_ANGLE_DEGREES = 45.0;
   private static final float ENRAGED_ROCK_DULLSHOT_SPEED = 1.45F;
   private static final double ENRAGED_ROCK_DULLSHOT_DAMAGE = 5.0;
   private static final int ENRAGED_ROCK_DULLSHOT_KNOCKBACK = 2;
   private int enragedRockFanCooldown = 0;
   private static final int NORMAL_CHARGE_TELEGRAPH_TICKS = 30;
   private static final int ENRAGED_CHARGE_TELEGRAPH_TICKS = 18;
   private static final double CHARGE_DIST = 20.0;
   private static final int CHARGE_MOVE_TICKS = 5;
   private static final double CHARGE_STEP = 0.5;
   private static final int CHARGE_BLOCKS_PER_TICK = 128;
   private static final float EXTRA_HP_PCT = 0.2F;
   private static final int BURROW_DESCEND_TICKS = 20;
   private static final int BURROW_HIDDEN_TICKS = 20;
   private static final int BURROW_TELEGRAPH_TICKS = 35;
   private static final int BURROW_ASCEND_TICKS = 15;
   private static final int BURROW_CHAIN_BUFFER = 25;
   private static final int BURROW_TUNNEL_SEARCH_RADIUS = 4;
   private static final int BURROW_TUNNEL_VERTICAL_SCAN = 18;
   private static final int BURROW_TUNNEL_MAX_NODES = 512;
   private static final int BURROW_TUNNEL_MAX_RESULTS = 8;
   private static final int BURROW_EMERGE_SEPARATION_BLOCKS = 3;
   private static final int KILL_BUFF_ADD_TICKS = 900;
   private static final int KILL_BUFF_MAX_TICKS = 9000;
   private int attackCooldownTicks = 0;
   private DestroyerEntity.ChargeState chargeState = DestroyerEntity.ChargeState.NONE;
   private int chargeTelegraphTicks = 0;
   private double chargeProgress = 0.0;
   private double chargeMaxDistance = 20.0;
   private Vec3 chargeStartPos = Vec3.ZERO;
   private Vec3 chargeAimPos = Vec3.ZERO;
   private Vec3 chargeDir = Vec3.ZERO;
   private final HashSet<Integer> chargeHitIds = new HashSet<>();
   private final LongOpenHashSet chargeSeenBlocks = new LongOpenHashSet();
   private final List<DestroyerEntity.PendingBlockBreak> chargeBlockQueue = new ArrayList<>();
   private int chargeBlockQueueIndex = 0;
   private DestroyerEntity.BurrowState burrowState = DestroyerEntity.BurrowState.NONE;
   private int burrowTicks = 0;
   private int burrowHiddenTicks = 0;
   private Vec3 burrowSurfacePos = null;
   private Vec3 burrowHiddenPos = null;
   private BlockPos burrowGroundBlock = null;
   private BlockPos burrowSourceGroundBlock = null;
   private boolean savedNoGravity = false;
   private boolean savedNoPhysics = false;
   private boolean specialPhysicsActive = false;
   Predicate<LivingEntity> validTarget = entity -> {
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

         if (entity instanceof Player p && (p.isCreative() || p.isSpectator())) {
            return false;
         }

         return entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
            : true;
      }
   };
   String prevAnim = "empty";

   public DestroyerEntity(SpawnEntity packet, Level world) {
      this((EntityType<DestroyerEntity>)ThedullingModEntities.DESTROYER.get(), world);
   }

   public DestroyerEntity(EntityType<DestroyerEntity> type, Level world) {
      super(type, world);
      this.xpReward = 190;
      this.setNoAi(false);
      this.setMaxUpStep(3.6F);
      this.resetSpecialAttackCooldown();
      this.resetEnragedRockFanCooldown();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "destroyer1");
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
      int ANIM_TICKS = 40;
      int HIT_TICK = 26;
      int COOLDOWN_TICKS = 40;
      this.goalSelector.addGoal(1, new DestroyerDelayedMeleeGoal(this, 1.0, false, 40, 26, 40));
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.targetSelector
         .addGoal(
            4,
            new ThroughWallsNearestTargetGoal<LivingEntity>(
               this,
               LivingEntity.class,
               10,
               false,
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

                     if (entity instanceof Player p && (p.isCreative() || p.isSpectator())) {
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
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "conformist"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "colossustep")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   private SoundEvent getBurrowSound() {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "hoarderburrow"));
      return sound != null ? sound : (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "mycofex_emerge"));
   }

   private SoundEvent getEmergeSound() {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "hoarderemerge"));
      return sound != null ? sound : (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "mycofex_emerge"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else if (this.isBurrowHidden()) {
         return false;
      } else {
         if (this.shouldReduceNonPlayerOrStatusDamage(source)) {
            amount *= 0.1F;
         }

         return super.hurt(source, amount);
      }
   }

   public boolean doHurtTarget(Entity target) {
      if (target instanceof LivingEntity le && this.isDullAlly(le)) {
         return false;
      }

      boolean hit = super.doHurtTarget(target);
      if (hit && target instanceof LivingEntity le && !(le instanceof Player) && !this.isDullAlly(le)) {
         float base = (float)this.getAttributeValue(Attributes.ATTACK_DAMAGE);
         if (base > 0.0F) {
            le.invulnerableTime = 0;
            le.hurt(this.level().damageSources().mobAttack(this), base);
         }
      }

      return hit;
   }

   private boolean shouldReduceNonPlayerOrStatusDamage(DamageSource source) {
      if (source == null) {
         return false;
      } else if (isStatusEffectDamage(source)) {
         return true;
      } else {
         Entity attacker = source.getEntity();
         return attacker instanceof LivingEntity && !(attacker instanceof Player);
      }
   }

   private static boolean isStatusEffectDamage(DamageSource source) {
      if (source == null) {
         return false;
      } else {
         String id = source.getMsgId();
         return "magic".equals(id) || "indirectMagic".equals(id) || "wither".equals(id) || "dragonBreath".equals(id);
      }
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public boolean isPickable() {
      return !this.isBurrowHidden() && super.isPickable();
   }

   public void push(Entity entity) {
   }

   public void knockback(double strength, double xRatio, double zRatio) {
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("AttackCooldown", this.attackCooldownTicks);
      compound.putInt("EnragedRockFanCooldown", this.enragedRockFanCooldown);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("AttackCooldown")) {
         this.attackCooldownTicks = compound.getInt("AttackCooldown");
      }

      if (compound.contains("EnragedRockFanCooldown")) {
         this.enragedRockFanCooldown = compound.getInt("EnragedRockFanCooldown");
      }

      this.resetSpecialMovementAfterLoad();
   }

   private void resetSpecialMovementAfterLoad() {
      this.chargeState = DestroyerEntity.ChargeState.NONE;
      this.chargeTelegraphTicks = 0;
      this.chargeProgress = 0.0;
      this.chargeHitIds.clear();
      this.chargeSeenBlocks.clear();
      this.chargeBlockQueue.clear();
      this.chargeBlockQueueIndex = 0;
      this.burrowState = DestroyerEntity.BurrowState.NONE;
      this.burrowTicks = 0;
      this.burrowHiddenTicks = 0;
      this.burrowSurfacePos = null;
      this.burrowHiddenPos = null;
      this.burrowGroundBlock = null;
      this.burrowSourceGroundBlock = null;
      this.setInvisible(false);
      this.setNoGravity(false);
      this.noPhysics = false;
      this.specialPhysicsActive = false;
   }

   public void baseTick() {
      super.baseTick();
      EnragementAttributeHelper.applyFodderMeleeBoost(this);
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.2);
      builder = builder.add(Attributes.MAX_HEALTH, 90.0);
      builder = builder.add(Attributes.ARMOR, 6.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 18.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 10.0);
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         if (this.level() instanceof ServerLevel server) {
            BurrowCoordinator.prune(server);
            if (this.isBusyWithSpecialAttack()) {
               this.getNavigation().stop();
               this.setDeltaMovement(Vec3.ZERO);
               this.hasImpulse = true;
            }

            if (!this.tickChargeAttack(server)) {
               if (!this.tickBurrowAttack(server)) {
                  this.setInvisible(false);
                  this.noPhysics = false;
                  LivingEntity target = this.getTarget();
                  if (target != null && target.isAlive()) {
                     if (EnragementManager.isEnraged(this)) {
                        this.tickEnragedRockFanAttack(server, target);
                        if (this.attackCooldownTicks > this.currentAttackMaxCooldownTicks()) {
                           this.attackCooldownTicks = this.currentAttackMaxCooldownTicks();
                        }
                     }

                     if (this.attackCooldownTicks > 0) {
                        this.attackCooldownTicks--;
                     } else {
                        this.resetSpecialAttackCooldown();
                        boolean mobGriefing = server.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
                        if (!mobGriefing) {
                           this.beginBurrowDescent();
                        } else {
                           if (EnragementManager.isEnraged(this)) {
                              if (this.random.nextFloat() < 0.75F) {
                                 this.beginChargeTelegraph(server, target);
                              } else {
                                 this.beginBurrowDescent();
                              }
                           } else if (this.random.nextBoolean()) {
                              this.beginBurrowDescent();
                           } else {
                              this.beginChargeTelegraph(server, target);
                           }
                        }
                     }
                  } else {
                     this.attackCooldownTicks = this.currentAttackMinCooldownTicks();
                     this.enragedRockFanCooldown = 5;
                  }
               }
            }
         }
      }
   }

   private int currentAttackMinCooldownTicks() {
      return EnragementManager.isEnraged(this) ? 50 : 80;
   }

   private int currentAttackMaxCooldownTicks() {
      return EnragementManager.isEnraged(this) ? 70 : 120;
   }

   private void resetSpecialAttackCooldown() {
      int min = this.currentAttackMinCooldownTicks();
      int max = this.currentAttackMaxCooldownTicks();
      this.attackCooldownTicks = min + this.random.nextInt(Math.max(1, max - min + 1));
   }

   private int currentChargeTelegraphTicks() {
      return EnragementManager.isEnraged(this) ? 18 : 30;
   }

   private void resetEnragedRockFanCooldown() {
      this.enragedRockFanCooldown = 25 + this.random.nextInt(11);
   }

   private void tickEnragedRockFanAttack(ServerLevel server, LivingEntity target) {
      if (EnragementManager.isEnraged(this)) {
         if (!this.isBurrowingOrHidden()) {
            if (target != null && target.isAlive()) {
               if (this.validTarget.test(target)) {
                  if (this.enragedRockFanCooldown > 0) {
                     this.enragedRockFanCooldown--;
                  } else if (!this.hasLineOfSight(target)) {
                     this.enragedRockFanCooldown = 8;
                  } else {
                     this.fireRockDullshotFan(server, target);
                     this.resetEnragedRockFanCooldown();
                  }
               }
            }
         }
      }
   }

   private void fireRockDullshotFan(ServerLevel server, LivingEntity target) {
      Vec3 from = this.getEyePosition();
      Vec3 to = target.getEyePosition().subtract(from);
      if (!(to.lengthSqr() < 1.0E-4)) {
         Vec3 baseDir = to.normalize();
         this.fireSingleRockDullshot(server, baseDir, -45.0);
         this.fireSingleRockDullshot(server, baseDir, -22.5);
         this.fireSingleRockDullshot(server, baseDir, 0.0);
         this.fireSingleRockDullshot(server, baseDir, 22.5);
         this.fireSingleRockDullshot(server, baseDir, 45.0);
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullshot"));
         if (sound != null) {
            server.playSound(null, this.getX(), this.getEyeY(), this.getZ(), sound, SoundSource.HOSTILE, 1.35F, 0.58F + this.random.nextFloat() * 0.12F);
         }

         this.entityData.set(SHOOT, true);
      }
   }

   private void fireSingleRockDullshot(ServerLevel server, Vec3 baseDir, double yawOffsetDegrees) {
      DullshotEntity shot = new DullshotEntity((EntityType<? extends DullshotEntity>)ThedullingModEntities.DULLSHOT.get(), this, server);
      shot.setVariant(DullshotEntity.DullshotVariant.ROCK);
      Vec3 dir = this.rotateHorizontal(baseDir, Math.toRadians(yawOffsetDegrees));
      Vec3 start = this.getEyePosition().add(dir.scale(0.65));
      shot.setOwner(this);
      shot.moveTo(start.x, start.y - 0.15, start.z, this.getYRot(), this.getXRot());
      shot.shoot(dir.x, dir.y, dir.z, 1.45F, 0.0F);
      shot.setSilent(true);
      shot.setCritArrow(false);
      shot.setBaseDamage(5.0);
      shot.setKnockback(2);
      server.addFreshEntity(shot);
   }

   private Vec3 rotateHorizontal(Vec3 dir, double radians) {
      double cos = Math.cos(radians);
      double sin = Math.sin(radians);
      double x = dir.x * cos - dir.z * sin;
      double z = dir.x * sin + dir.z * cos;
      Vec3 rotated = new Vec3(x, dir.y, z);
      return rotated.lengthSqr() < 1.0E-4 ? dir : rotated.normalize();
   }

   private boolean isBusyWithSpecialAttack() {
      return this.chargeState != DestroyerEntity.ChargeState.NONE || this.burrowState != DestroyerEntity.BurrowState.NONE;
   }

   private boolean tickChargeAttack(ServerLevel server) {
      if (this.chargeState == DestroyerEntity.ChargeState.NONE) {
         return false;
      } else {
         this.getNavigation().stop();
         if (this.chargeState == DestroyerEntity.ChargeState.TELEGRAPHING) {
            this.tickChargeTelegraph(server);
            return true;
         } else if (this.chargeState == DestroyerEntity.ChargeState.CHARGING) {
            this.tickChargeMotion(server);
            return true;
         } else {
            return true;
         }
      }
   }

   private void beginChargeTelegraph(ServerLevel server, LivingEntity target) {
      if (server.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
         this.getNavigation().stop();
         this.setDeltaMovement(Vec3.ZERO);
         this.chargeState = DestroyerEntity.ChargeState.TELEGRAPHING;
         this.chargeTelegraphTicks = this.currentChargeTelegraphTicks();
         this.chargeHitIds.clear();
         this.chargeSeenBlocks.clear();
         this.chargeBlockQueue.clear();
         this.chargeBlockQueueIndex = 0;
         this.chargeProgress = 0.0;
         this.chargeMaxDistance = 20.0;
         this.chargeStartPos = this.position();
         this.chargeAimPos = target.position().add(0.0, Math.max(0.1, (double)target.getBbHeight() * 0.35), 0.0);
         Vec3 dir = this.chargeAimPos.subtract(this.chargeStartPos);
         if (dir.lengthSqr() < 1.0E-6) {
            dir = this.getLookAngle();
         }

         this.chargeDir = dir.normalize();
         this.spawnSparseEndRodBeam(server, this.getEyePosition(), this.chargeAimPos, 0.85);
         this.playTelegraphSound(server);
      }
   }

   private void tickChargeTelegraph(ServerLevel server) {
      this.setDeltaMovement(Vec3.ZERO);
      this.chargeTelegraphTicks--;
      if (this.chargeTelegraphTicks % 2 == 0 || this.chargeTelegraphTicks <= 5) {
         this.spawnSparseEndRodBeam(server, this.getEyePosition(), this.chargeAimPos, 0.85);
      }

      if (this.chargeTelegraphTicks <= 0) {
         this.startChargeMotion(server);
      }
   }

   private void startChargeMotion(ServerLevel server) {
      if (!server.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
         this.cancelCharge();
      } else {
         this.beginSpecialPhysics();
         this.chargeState = DestroyerEntity.ChargeState.CHARGING;
         this.chargeProgress = 0.0;
         this.chargeHitIds.clear();
         this.chargeStartPos = this.position();
         Vec3 dir = this.chargeAimPos.subtract(this.chargeStartPos);
         if (dir.lengthSqr() < 1.0E-6) {
            dir = this.getLookAngle();
         }

         this.chargeDir = dir.normalize();
         this.buildChargeBreakQueue(server);
         this.triggerChargeScreenShake(server, this.getX(), this.getY() + (double)this.getBbHeight() * 0.5, this.getZ());
         this.playDestroyerChargeSound(server);
      }
   }

   private void tickChargeMotion(ServerLevel server) {
      this.processQueuedChargeBlocks(server);
      double perTick = this.chargeMaxDistance / 5.0;
      double nextProgress = Math.min(this.chargeMaxDistance, this.chargeProgress + perTick);
      Vec3 from = this.chargeStartPos.add(this.chargeDir.scale(this.chargeProgress));
      Vec3 to = this.chargeStartPos.add(this.chargeDir.scale(nextProgress));
      this.sweepHitEntities(server, from, to);
      this.setSpecialPos(to);
      this.chargeProgress = nextProgress;
      if (this.chargeProgress >= this.chargeMaxDistance - 1.0E-6) {
         this.processQueuedChargeBlocks(server);
         this.endChargeMotion();
      }
   }

   private void cancelCharge() {
      this.chargeState = DestroyerEntity.ChargeState.NONE;
      this.chargeTelegraphTicks = 0;
      this.chargeProgress = 0.0;
      this.chargeHitIds.clear();
      this.chargeSeenBlocks.clear();
      this.chargeBlockQueue.clear();
      this.chargeBlockQueueIndex = 0;
      this.endSpecialPhysics();
   }

   private void endChargeMotion() {
      this.chargeState = DestroyerEntity.ChargeState.NONE;
      this.chargeTelegraphTicks = 0;
      this.chargeProgress = 0.0;
      this.chargeHitIds.clear();
      this.chargeSeenBlocks.clear();
      this.chargeBlockQueue.clear();
      this.chargeBlockQueueIndex = 0;
      this.endSpecialPhysics();
   }

   private void playTelegraphSound(ServerLevel server) {
      SoundEvent telegraph = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "telegraph"));
      if (telegraph != null) {
         server.playSound(null, this.blockPosition(), telegraph, SoundSource.HOSTILE, 2.0F, 0.6F + this.random.nextFloat() * 0.1F);
      }
   }

   private void playDestroyerChargeSound(ServerLevel server) {
      SoundEvent charge = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "destroyercharge"));
      if (charge != null) {
         server.playSound(null, this.blockPosition(), charge, SoundSource.HOSTILE, 2.2F, 0.9F + this.random.nextFloat() * 0.2F);
      }
   }

   private void triggerChargeScreenShake(ServerLevel server, double x, double y, double z) {
      if (DullingNetwork.CHANNEL != null) {
         DullingNetwork.CHANNEL
            .send(PacketDistributor.NEAR.with(() -> new TargetPoint(x, y, z, 48.0, server.dimension())), new ScreenShakeS2CPacket(10, 2.35F));
      }
   }

   private void buildChargeBreakQueue(ServerLevel server) {
      this.chargeSeenBlocks.clear();
      this.chargeBlockQueue.clear();
      this.chargeBlockQueueIndex = 0;
      this.chargeMaxDistance = 20.0;
      boolean hitUnbreakable = false;

      for (double traveled = 0.0; traveled <= 20.000001 && !hitUnbreakable; traveled += 0.5) {
         Vec3 p = this.chargeStartPos.add(this.chargeDir.scale(traveled));
         AABB box = this.getBoundingBox().move(p.x - this.getX(), p.y - this.getY(), p.z - this.getZ()).inflate(0.08);
         int minX = Mth.floor(box.minX);
         int maxX = Mth.floor(box.maxX);
         int minY = Mth.floor(box.minY);
         int maxY = Mth.floor(box.maxY);
         int minZ = Mth.floor(box.minZ);
         int maxZ = Mth.floor(box.maxZ);
         MutableBlockPos cursor = new MutableBlockPos();

         for (int x = minX; x <= maxX && !hitUnbreakable; x++) {
            for (int y = minY; y <= maxY && !hitUnbreakable; y++) {
               for (int z = minZ; z <= maxZ; z++) {
                  cursor.set(x, y, z);
                  if (server.hasChunkAt(cursor)) {
                     BlockState state = server.getBlockState(cursor);
                     if (!state.isAir()) {
                        if (state.getDestroySpeed(server, cursor) < 0.0F) {
                           this.chargeMaxDistance = Math.max(0.0, traveled - 0.5);
                           hitUnbreakable = true;
                           break;
                        }

                        long key = BlockPos.asLong(x, y, z);
                        if (this.chargeSeenBlocks.add(key)) {
                           this.chargeBlockQueue.add(new DestroyerEntity.PendingBlockBreak(cursor.immutable(), traveled));
                        }
                     }
                  }
               }
            }
         }
      }

      this.chargeBlockQueue.sort(Comparator.comparingDouble(px -> px.distance));
   }

   private void processQueuedChargeBlocks(ServerLevel server) {
      int broken = 0;
      int checked = 0;
      int maxChecks = 512;

      while (this.chargeBlockQueueIndex < this.chargeBlockQueue.size() && broken < 128 && checked < maxChecks) {
         checked++;
         DestroyerEntity.PendingBlockBreak pending = this.chargeBlockQueue.get(this.chargeBlockQueueIndex++);
         BlockPos pos = pending.pos;
         if (server.hasChunkAt(pos)) {
            BlockState state = server.getBlockState(pos);
            if (!state.isAir() && !(state.getDestroySpeed(server, pos) < 0.0F)) {
               if (this.random.nextFloat() < 0.035F) {
                  server.sendParticles(
                     new BlockParticleOption(ParticleTypes.BLOCK, state),
                     (double)pos.getX() + 0.5,
                     (double)pos.getY() + 0.5,
                     (double)pos.getZ() + 0.5,
                     2,
                     0.22,
                     0.22,
                     0.22,
                     0.035
                  );
               }

               if (this.random.nextFloat() < 0.1F) {
                  SoundType sound = state.getSoundType(server, pos, this);
                  server.playSound(null, pos, sound.getBreakSound(), SoundSource.HOSTILE, 0.75F, 0.75F + this.random.nextFloat() * 0.35F);
               }

               server.destroyBlock(pos, false, this);
               broken++;
            }
         }
      }
   }

   private void sweepHitEntities(ServerLevel server, Vec3 from, Vec3 to) {
      Vec3 delta = to.subtract(from);
      double dist = delta.length();
      if (!(dist < 1.0E-6)) {
         Vec3 dir = delta.scale(1.0 / dist);

         for (double traveled = 0.0; traveled <= dist + 1.0E-6; traveled += 0.5) {
            Vec3 p = from.add(dir.scale(traveled));
            AABB hitBox = this.getBoundingBox().move(p.x - this.getX(), p.y - this.getY(), p.z - this.getZ()).inflate(0.25);

            for (LivingEntity le : server.getEntitiesOfClass(LivingEntity.class, hitBox, e -> e.isAlive() && e != this)) {
               if (!this.isDullAlly(le) && this.chargeHitIds.add(le.getId())) {
                  this.dealChargeDamage(le);
               }
            }
         }
      }
   }

   private void spawnSparseEndRodBeam(ServerLevel server, Vec3 from, Vec3 to, double step) {
      Vec3 delta = to.subtract(from);
      double dist = delta.length();
      if (!(dist < 0.01)) {
         Vec3 dir = delta.scale(1.0 / dist);
         int points = (int)Math.ceil(dist / step);

         for (int i = 0; i <= points; i++) {
            Vec3 p = from.add(dir.scale((double)i * step));
            server.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
         }
      }
   }

   private void dealChargeDamage(LivingEntity victim) {
      if (!this.isDullAlly(victim)) {
         victim.invulnerableTime = 0;
         boolean hit = this.doHurtTarget(victim);
         if (hit) {
            float extra = victim.getMaxHealth() * 0.2F;
            victim.invulnerableTime = 0;
            victim.hurt(this.level().damageSources().mobAttack(this), extra);
         }
      }
   }

   private boolean tickBurrowAttack(ServerLevel server) {
      if (this.burrowState == DestroyerEntity.BurrowState.NONE) {
         return false;
      } else if (this.burrowState != DestroyerEntity.BurrowState.ASCENDING && this.shouldAbortCurrentBurrow()) {
         this.abortBurrowAndEmerge();
         return true;
      } else {
         switch (this.burrowState) {
            case DESCENDING:
               this.handleDescendingState();
               break;
            case HIDDEN:
               this.handleHiddenState();
               break;
            case TELEGRAPHING:
               this.handleTelegraphState();
               break;
            case ASCENDING:
               this.handleAscendingState();
         }

         this.setInvisible(this.isBurrowHidden());
         this.noPhysics = this.burrowState != DestroyerEntity.BurrowState.NONE;
         return true;
      }
   }

   public boolean isBurrowHidden() {
      return this.burrowState == DestroyerEntity.BurrowState.HIDDEN || this.burrowState == DestroyerEntity.BurrowState.TELEGRAPHING;
   }

   public boolean isBurrowingOrHidden() {
      return this.burrowState != DestroyerEntity.BurrowState.NONE;
   }

   private void beginBurrowDescent() {
      if (this.burrowState == DestroyerEntity.BurrowState.NONE && this.chargeState == DestroyerEntity.ChargeState.NONE) {
         this.burrowState = DestroyerEntity.BurrowState.DESCENDING;
         this.burrowTicks = 0;
         this.getNavigation().stop();
         this.setDeltaMovement(Vec3.ZERO);
         this.burrowSurfacePos = this.position();
         BlockPos currentGround = this.findVisibleEmergenceGround(this.getX(), this.getY(), this.getZ());
         if (currentGround == null) {
            currentGround = this.blockPosition().below();
         }

         this.burrowSourceGroundBlock = currentGround.immutable();
         this.burrowGroundBlock = currentGround.immutable();
         this.burrowHiddenPos = this.burrowSurfacePos.subtract(0.0, (double)this.getBbHeight() + 0.25, 0.0);
         SoundEvent burrowSound = this.getBurrowSound();
         if (burrowSound != null) {
            this.level().playSound(null, this.blockPosition(), burrowSound, this.getSoundSource(), 2.0F, 0.9F + this.random.nextFloat() * 0.1F);
         }
      }
   }

   private void handleDescendingState() {
      this.burrowTicks++;
      double t = Math.min(1.0, (double)this.burrowTicks / 20.0);
      Vec3 pos = lerpVec(this.burrowSurfacePos, this.burrowHiddenPos, t);
      this.setPos(pos.x, pos.y, pos.z);
      this.spawnBurrowDebris(18);
      if (this.burrowTicks >= 20) {
         this.burrowState = DestroyerEntity.BurrowState.HIDDEN;
         this.burrowTicks = 0;
         this.burrowHiddenTicks = 20;
         this.setInvisible(true);
      }
   }

   private void handleHiddenState() {
      if (this.burrowHiddenPos != null) {
         this.setPos(this.burrowHiddenPos.x, this.burrowHiddenPos.y, this.burrowHiddenPos.z);
      }

      if (this.burrowHiddenTicks > 0) {
         this.burrowHiddenTicks--;
      } else {
         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            this.beginTelegraphUnderTarget(target);
         } else {
            this.beginTelegraphAtCurrentPosition();
         }
      }
   }

   private boolean shouldAbortCurrentBurrow() {
      LivingEntity target = this.getTarget();
      if (target != null && target.isAlive()) {
         if (target.level() != this.level()) {
            return true;
         } else {
            if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
               return true;
            }

            return false;
         }
      } else {
         return true;
      }
   }

   private void abortBurrowAndEmerge() {
      BurrowCoordinator.clearOwner(this.getUUID());
      BlockPos ground = this.burrowGroundBlock;
      double searchY = this.burrowSurfacePos != null ? this.burrowSurfacePos.y : this.getY() + (double)this.getBbHeight();
      if (ground == null || !this.hasVisibleSurfaceAbove(ground)) {
         ground = this.findVisibleEmergenceGround(this.getX(), searchY, this.getZ());
      }

      if (ground == null) {
         this.finishBurrowImmediately();
      } else {
         double sx = (double)ground.getX() + 0.5;
         double sy = (double)ground.getY() + 1.0;
         double sz = (double)ground.getZ() + 0.5;
         this.burrowGroundBlock = ground.immutable();
         this.burrowSurfacePos = new Vec3(sx, sy, sz);
         this.burrowHiddenPos = this.position();
         this.burrowState = DestroyerEntity.BurrowState.ASCENDING;
         this.burrowTicks = 0;
         this.burrowHiddenTicks = 0;
         this.setInvisible(false);
         this.playBurrowEmergeEffects();
      }
   }

   private void finishBurrowImmediately() {
      BurrowCoordinator.clearOwner(this.getUUID());
      this.burrowState = DestroyerEntity.BurrowState.NONE;
      this.burrowTicks = 0;
      this.burrowHiddenTicks = 0;
      this.setInvisible(false);
      this.noPhysics = false;
      this.burrowSurfacePos = null;
      this.burrowHiddenPos = null;
      this.burrowGroundBlock = null;
      this.burrowSourceGroundBlock = null;
   }

   private boolean hasVisibleSurfaceAbove(BlockPos ground) {
      if (this.level() instanceof ServerLevel server && ground != null) {
         BlockState state = server.getBlockState(ground);
         if (state.isAir()) {
            return false;
         }

         if (!state.getFluidState().isEmpty()) {
            return false;
         }

         if (!state.blocksMotion()) {
            return false;
         }

         if (!state.isFaceSturdy(server, ground, Direction.UP)) {
            return false;
         }

         BlockPos above = ground.above();
         BlockState aboveState = server.getBlockState(above);
         if (!aboveState.getFluidState().isEmpty()) {
            return false;
         }

         if (!aboveState.getCollisionShape(server, above).isEmpty()) {
            return false;
         }

         return true;
      }

      return false;
   }

   private BlockPos findVisibleEmergenceGround(double x, double startY, double z) {
      if (this.level() instanceof ServerLevel server) {
         int var14 = Mth.floor(x);
         int iz = Mth.floor(z);
         int maxY = Mth.clamp(Mth.floor(startY), server.getMinBuildHeight(), server.getMaxBuildHeight() - 2);
         int minY = server.getMinBuildHeight();
         MutableBlockPos cursor = new MutableBlockPos();

         for (int y = maxY; y >= minY; y--) {
            cursor.set(var14, y, iz);
            if (this.hasVisibleSurfaceAbove(cursor)) {
               return cursor.immutable();
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private void beginTelegraphAtGround(BlockPos ground) {
      if (ground == null) {
         this.beginTelegraphAtCurrentPosition();
      } else {
         double sx = (double)ground.getX() + 0.5;
         double sy = (double)ground.getY() + 1.0;
         double sz = (double)ground.getZ() + 0.5;
         this.burrowGroundBlock = ground.immutable();
         this.burrowSurfacePos = new Vec3(sx, sy, sz);
         this.burrowHiddenPos = new Vec3(sx, sy - (double)this.getBbHeight() - 0.25, sz);
         this.setPos(this.burrowHiddenPos.x, this.burrowHiddenPos.y, this.burrowHiddenPos.z);
         this.startEmergenceTelegraph();
      }
   }

   private void beginTelegraphAtCurrentPosition() {
      double searchY = this.burrowSurfacePos != null ? this.burrowSurfacePos.y : this.getY() + (double)this.getBbHeight();
      BlockPos ground = this.findVisibleEmergenceGround(this.getX(), searchY, this.getZ());
      if (ground == null) {
         ground = this.burrowGroundBlock != null ? this.burrowGroundBlock : this.blockPosition().below();
      }

      this.beginTelegraphAtGround(ground);
   }

   private void beginTelegraphUnderTarget(LivingEntity target) {
      if (!(this.level() instanceof ServerLevel server)) {
         this.beginTelegraphAtCurrentPosition();
      } else {
         BlockPos sourceGround = this.burrowSourceGroundBlock;
         if (sourceGround == null || !this.hasVisibleSurfaceAbove(sourceGround)) {
            double searchY = this.burrowSurfacePos != null ? this.burrowSurfacePos.y : this.getY();
            sourceGround = this.findVisibleEmergenceGround(this.getX(), searchY, this.getZ());
         }

         if (sourceGround == null) {
            this.beginTelegraphAtCurrentPosition();
         } else {
            this.burrowSourceGroundBlock = sourceGround.immutable();
            List<BlockPos> candidates = BurrowTunnelMapper.findConnectedEmergenceGrounds(server, sourceGround, target, 4, 18, 512, 8);
            if (candidates.isEmpty()) {
               this.beginTelegraphAtCurrentPosition();
            } else {
               BurrowCoordinator.Plan plan = BurrowCoordinator.reserve(server, this, target, candidates, 35, 25, 3);
               if (!plan.success || plan.ground == null) {
                  this.beginTelegraphAtCurrentPosition();
               } else if (plan.delayTicks > 0) {
                  this.burrowGroundBlock = plan.ground.immutable();
                  this.burrowHiddenTicks = plan.delayTicks;
               } else {
                  this.beginTelegraphAtGround(plan.ground);
               }
            }
         }
      }
   }

   private void startEmergenceTelegraph() {
      this.burrowState = DestroyerEntity.BurrowState.TELEGRAPHING;
      this.burrowTicks = 35;
      BlockPos origin = this.getBurrowOriginBlock();
      SoundEvent burrowSound = this.getBurrowSound();
      if (burrowSound != null) {
         this.level().playSound(null, origin, burrowSound, this.getSoundSource(), 1.5F, 0.55F + this.random.nextFloat() * 0.1F);
      }

      if (this.level() instanceof ServerLevel server) {
         VanityRumbleManager.Settings rumble = new VanityRumbleManager.Settings()
            .radius(5)
            .durationTicks(35)
            .findSolidRange(0, 0)
            .transform(0.01F, 1.06F, 4.0F)
            .requireSturdyBelow(true)
            .jitterY(0.08F, 0.34F)
            .horizJitter(0.06F)
            .updateEveryTicks(2)
            .interpTicks(2, 6)
            .initSpawnsPerTick(220);
         VanityRumbleManager.start(server, origin, rumble);
      }
   }

   private void handleTelegraphState() {
      if (this.burrowHiddenPos != null) {
         this.setPos(this.burrowHiddenPos.x, this.burrowHiddenPos.y, this.burrowHiddenPos.z);
      }

      this.burrowTicks--;
      if (this.burrowTicks <= 0) {
         this.burrowState = DestroyerEntity.BurrowState.ASCENDING;
         this.burrowTicks = 0;
         this.setInvisible(false);
         this.playBurrowEmergeEffects();
      }
   }

   private void playBurrowEmergeEffects() {
      BlockPos origin = this.getBurrowOriginBlock();
      SoundEvent emergeSound = this.getEmergeSound();
      if (emergeSound != null) {
         this.level().playSound(null, origin, emergeSound, this.getSoundSource(), 2.0F, 1.0F + this.random.nextFloat() * 0.1F);
      }

      if (this.level() instanceof ServerLevel server) {
         double sx = this.burrowSurfacePos != null ? this.burrowSurfacePos.x : this.getX();
         double sy = this.burrowGroundBlock != null ? (double)this.burrowGroundBlock.getY() + 1.15 : this.getY() + 0.25;
         double sz = this.burrowSurfacePos != null ? this.burrowSurfacePos.z : this.getZ();
         this.spawnBoneBurst(server, sx, sy, sz, 64, 1.7, 0.18, 0.6, 0.32, 0.9);
         VanityWaveManager.Settings wave = new VanityWaveManager.Settings()
            .maxRing(5)
            .stepTicks(2)
            .poleToDiagonalDelayTicks(2)
            .findSolidRange(3, 3)
            .sphericalTerrainFollow(true)
            .includeOrigin(true)
            .heightFalloffPerBlock(0.07F)
            .transform(0.01F, 1.04F, 0.05F)
            .viewRange(64.0F)
            .requireSturdyBelow(true)
            .requireClearAbove(true)
            .anim(0, 4, 1, 8)
            .maxPopsPerTick(192);
         VanityWaveManager.start(server, origin, wave);
      }
   }

   private void handleAscendingState() {
      this.burrowTicks++;
      double t = Math.min(1.0, (double)this.burrowTicks / 15.0);
      Vec3 pos = lerpVec(this.burrowHiddenPos, this.burrowSurfacePos, t);
      this.setPos(pos.x, pos.y, pos.z);
      this.spawnBurrowDebris(24);
      if (this.burrowTicks >= 15) {
         BurrowCoordinator.clearOwner(this.getUUID());
         this.burrowState = DestroyerEntity.BurrowState.NONE;
         this.burrowTicks = 0;
         this.burrowHiddenTicks = 0;
         this.setInvisible(false);
         this.noPhysics = false;
         this.burrowSourceGroundBlock = null;
         if (this.burrowSurfacePos != null) {
            this.setPos(this.burrowSurfacePos.x, this.burrowSurfacePos.y, this.burrowSurfacePos.z);
         }

         this.burrowSurfacePos = null;
         this.burrowHiddenPos = null;
         this.burrowGroundBlock = null;
      }
   }

   private BlockPos getBurrowOriginBlock() {
      if (this.burrowGroundBlock != null) {
         return this.burrowGroundBlock;
      } else {
         return this.burrowSurfacePos != null ? BlockPos.containing(this.burrowSurfacePos) : this.blockPosition().below();
      }
   }

   private void spawnBurrowDebris(int count) {
      if (this.level() instanceof ServerLevel server) {
         BlockPos particlePos = this.burrowGroundBlock != null ? this.burrowGroundBlock : this.blockPosition().below();
         if (server.hasChunkAt(particlePos)) {
            BlockState state = server.getBlockState(particlePos);
            if (!state.isAir()) {
               double px = this.burrowSurfacePos != null ? this.burrowSurfacePos.x : this.getX();
               double py = this.burrowGroundBlock != null ? (double)this.burrowGroundBlock.getY() + 1.05 : this.getY() + 0.15;
               double pz = this.burrowSurfacePos != null ? this.burrowSurfacePos.z : this.getZ();
               server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), px, py, pz, count, 1.2, 0.18, 1.2, 0.16);
            }
         }
      }
   }

   private void spawnBoneBurst(
      ServerLevel server,
      double cx,
      double cy,
      double cz,
      int count,
      double spawnRadius,
      double horizontalMin,
      double horizontalMax,
      double verticalMin,
      double verticalMax
   ) {
      for (int i = 0; i < count; i++) {
         double angle = this.random.nextDouble() * Math.PI * 2.0;
         double radius = this.random.nextDouble() * spawnRadius;
         double sx = cx + Math.cos(angle) * radius;
         double sz = cz + Math.sin(angle) * radius;
         double horizontalSpeed = horizontalMin + this.random.nextDouble() * Math.max(0.0, horizontalMax - horizontalMin);
         double vx = Math.cos(angle) * horizontalSpeed;
         double vz = Math.sin(angle) * horizontalSpeed;
         double vy = verticalMin + this.random.nextDouble() * Math.max(0.0, verticalMax - verticalMin);
         server.sendParticles((SimpleParticleType)ThedullingModParticleTypes.RUBBLE.get(), sx, cy, sz, 0, vx, vy, vz, 1.0);
      }
   }

   private void beginSpecialPhysics() {
      if (!this.specialPhysicsActive) {
         this.specialPhysicsActive = true;
         this.savedNoGravity = this.isNoGravity();
         this.savedNoPhysics = this.noPhysics;
         this.setNoGravity(true);
         this.noPhysics = true;
         this.setDeltaMovement(Vec3.ZERO);
         this.hasImpulse = true;
      }
   }

   private void endSpecialPhysics() {
      if (this.specialPhysicsActive) {
         this.specialPhysicsActive = false;
         this.setNoGravity(this.savedNoGravity);
         this.noPhysics = this.savedNoPhysics;
         this.hasImpulse = true;
      }
   }

   private void setSpecialPos(Vec3 pos) {
      this.setPos(pos.x, pos.y, pos.z);
      this.setDeltaMovement(Vec3.ZERO);
      this.hasImpulse = true;
   }

   private boolean isDullAlly(LivingEntity e) {
      if (e == null) {
         return false;
      } else {
         return !e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? false
            : e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0;
      }
   }

   private static Vec3 lerpVec(Vec3 from, Vec3 to, double t) {
      if (from == null) {
         return to != null ? to : Vec3.ZERO;
      } else {
         return to == null ? from : new Vec3(Mth.lerp(t, from.x, to.x), Mth.lerp(t, from.y, to.y), Mth.lerp(t, from.z, to.z));
      }
   }

   private PlayState movementPredicate(AnimationState event) {
      if (!this.animationprocedure.equals("empty")) {
         return PlayState.STOP;
      } else if ((event.isMoving() || !(event.getLimbSwingAmount() > -0.15F) || !(event.getLimbSwingAmount() < 0.15F)) && !this.isAggressive()) {
         return event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return this.isAggressive() && event.isMoving()
            ? event.setAndContinue(RawAnimation.begin().thenLoop("run"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
      }
   }

   private PlayState attackingPredicate(AnimationState event) {
      double d1 = this.getX() - this.xOld;
      double d0 = this.getZ() - this.zOld;
      float velocity = (float)Math.sqrt(d1 * d1 + d0 * d0);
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

   public void awardKillScore(Entity killed, int score, DamageSource source) {
      super.awardKillScore(killed, score, source);
      if (!this.level().isClientSide) {
         if (killed instanceof LivingEntity) {
            this.stackOrAddKillBuff(MobEffects.MOVEMENT_SPEED, 0);
            this.stackOrAddKillBuff(MobEffects.DAMAGE_RESISTANCE, 2);
            this.stackOrAddKillBuff(MobEffects.DAMAGE_BOOST, 1);
         }
      }
   }

   private void stackOrAddKillBuff(MobEffect effect, int desiredAmp) {
      MobEffectInstance cur = this.getEffect(effect);
      int curDur = cur != null ? cur.getDuration() : 0;
      int curAmp = cur != null ? cur.getAmplifier() : -1;
      int outAmp = Math.max(curAmp, desiredAmp);
      int outDur = curDur >= 9000 ? curDur : Math.min(9000, curDur + 900);
      this.addEffect(new MobEffectInstance(effect, outDur, outAmp, false, true, true));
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static enum BurrowState {
      NONE,
      DESCENDING,
      HIDDEN,
      TELEGRAPHING,
      ASCENDING;
   }

   private static enum ChargeState {
      NONE,
      TELEGRAPHING,
      CHARGING;
   }

   private static class PendingBlockBreak {
      final BlockPos pos;
      final double distance;

      PendingBlockBreak(BlockPos pos, double distance) {
         this.pos = pos;
         this.distance = distance;
      }
   }
}
