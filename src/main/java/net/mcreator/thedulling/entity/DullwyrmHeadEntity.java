package net.mcreator.thedulling.entity;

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
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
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
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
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

public class DullwyrmHeadEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DullwyrmHeadEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DullwyrmHeadEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DullwyrmHeadEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private final ServerBossEvent bossInfo = new ServerBossEvent(this.getDisplayName(), BossBarColor.GREEN, BossBarOverlay.NOTCHED_6);
   private boolean segmentsSpawned = false;
   private static final int MAX_SEGMENTS = 7;
   private int blockBreakParticleCooldown = 0;
   private static final int TUNNEL_BLOCKS_PER_TICK = 18;
   private static final double TUNNEL_BOX_INFLATE = 0.45;
   private int attackCooldownTicks = 0;
   private int currentAttackId = 0;
   private int attackTicks = 0;
   private int apostleCooldownTicks = 0;
   private int nextAttackId = 1;
   private boolean orbiting = false;
   private boolean hasOrbitParams = false;
   private double orbitRadius = 10.0;
   private float orbitAngle = 0.0F;
   private float orbitAngularSpeed = 0.03F;
   private double orbitYOffset = 4.0;
   private double orbitTilt = 2.0;
   private Vec3 lastAggroCenter = Vec3.ZERO;
   private boolean hasLastAggroCenter = false;
   String prevAnim = "empty";

   public DullwyrmHeadEntity(SpawnEntity packet, Level world) {
      this((EntityType<DullwyrmHeadEntity>)ThedullingModEntities.DULLWYRM_HEAD.get(), world);
   }

   public DullwyrmHeadEntity(EntityType<DullwyrmHeadEntity> type, Level world) {
      super(type, world);
      this.xpReward = 333;
      this.setNoAi(false);
      this.setMaxUpStep(0.0F);
      this.setPersistenceRequired();
      this.setNoGravity(true);
      this.noPhysics = true;
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "dullwyrm1");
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
      this.targetSelector
         .addGoal(
            1,
            new NearestAttackableTargetGoal(
               this,
               LivingEntity.class,
               32,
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

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "church"));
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
      } else if (source.getDirectEntity() instanceof ThrownPotion || source.getDirectEntity() instanceof AreaEffectCloud) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.CACTUS)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
         return false;
      } else if (source.is(DamageTypes.FALLING_ANVIL)) {
         return false;
      } else if (source.is(DamageTypes.DRAGON_BREATH)) {
         return false;
      } else if (source.is(DamageTypes.WITHER)) {
         return false;
      } else if (source.is(DamageTypes.WITHER_SKULL)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("SegmentsSpawned", this.segmentsSpawned);
      compound.putInt("NextAttackId", this.nextAttackId);
      compound.putInt("ApostleCooldown", this.apostleCooldownTicks);
      if (this.hasLastAggroCenter) {
         compound.putDouble("LastAggroX", this.lastAggroCenter.x);
         compound.putDouble("LastAggroY", this.lastAggroCenter.y);
         compound.putDouble("LastAggroZ", this.lastAggroCenter.z);
         compound.putBoolean("HasLastAggro", true);
      }
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("SegmentsSpawned")) {
         this.segmentsSpawned = compound.getBoolean("SegmentsSpawned");
      }

      if (compound.contains("NextAttackId")) {
         this.nextAttackId = compound.getInt("NextAttackId");
      }

      if (compound.contains("ApostleCooldown")) {
         this.apostleCooldownTicks = compound.getInt("ApostleCooldown");
      }

      if (compound.getBoolean("HasLastAggro")) {
         double x = compound.getDouble("LastAggroX");
         double y = compound.getDouble("LastAggroY");
         double z = compound.getDouble("LastAggroZ");
         this.lastAggroCenter = new Vec3(x, y, z);
         this.hasLastAggroCenter = true;
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public boolean canChangeDimensions() {
      return false;
   }

   public void startSeenByPlayer(ServerPlayer player) {
      super.startSeenByPlayer(player);
      this.bossInfo.addPlayer(player);
   }

   public void stopSeenByPlayer(ServerPlayer player) {
      super.stopSeenByPlayer(player);
      this.bossInfo.removePlayer(player);
   }

   public void customServerAiStep() {
      super.customServerAiStep();
      this.bossInfo.setProgress(this.getHealth() / this.getMaxHealth());
      if (!this.level().isClientSide) {
         this.setNoGravity(true);
         this.noPhysics = true;
         this.setDeltaMovement(Vec3.ZERO);
         if (!this.segmentsSpawned) {
            this.segmentsSpawned = true;
            this.spawnSegments();
         }

         this.ensureSegments();
         if (this.attackCooldownTicks > 0) {
            this.attackCooldownTicks--;
         }

         if (this.apostleCooldownTicks > 0) {
            this.apostleCooldownTicks--;
         }

         LivingEntity target = this.getTarget();
         if (target != null && target.isAlive()) {
            this.lastAggroCenter = target.position();
            this.hasLastAggroCenter = true;
            this.updateCombatAI(target);
         } else {
            this.currentAttackId = 0;
            this.attackTicks = 0;
            this.orbiting = false;
            this.updateIdleOrbitMovement();
         }

         this.clearBlocksWhileMoving();
      }
   }

   private void spawnSegments() {
      if (this.level() instanceof ServerLevel serverLevel) {
         Object var13 = this;
         byte segmentCount = 7;
         double spacing = 1.0;
         Vec3 look = this.getLookAngle().normalize();
         if (look.lengthSqr() < 1.0E-4) {
            look = new Vec3(0.0, 0.0, 1.0);
         }

         for (int i = 0; i < segmentCount; i++) {
            Entity seg = ((EntityType)ThedullingModEntities.DULLWYRM_BODY.get()).create(serverLevel);
            if (seg != null) {
               double backOffset = (double)(i + 1) * spacing;
               Vec3 spawnPos = this.position().subtract(look.scale(backOffset));
               seg.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, this.getYRot(), this.getXRot());
               if (seg instanceof DullwyrmBodyEntity body) {
                  body.setHeadId(this.getId());
                  body.setParentId(var13.getId());
                  body.setSegmentIndex(i + 1);
               }

               serverLevel.addFreshEntity(seg);
               var13 = seg;
            }
         }
      }
   }

   private void ensureSegments() {
      if (this.level() instanceof ServerLevel serverLevel) {
         int var11 = 0;
         int highestIndex = 0;
         Object last = this;

         for (DullwyrmBodyEntity body : serverLevel.getEntitiesOfClass(DullwyrmBodyEntity.class, this.getBoundingBox().inflate(256.0))) {
            if (body.getHeadId() == this.getId()) {
               var11++;
               if (body.getSegmentIndex() > highestIndex) {
                  highestIndex = body.getSegmentIndex();
                  last = body;
               }
            }
         }

         if (var11 < 7) {
            double spacing = 1.0;
            Vec3 baseLook = last.getLookAngle();
            if (baseLook.lengthSqr() < 1.0E-4) {
               baseLook = new Vec3(0.0, 0.0, 1.0);
            }

            baseLook = baseLook.normalize();

            for (int i = var11; i < 7; i++) {
               DullwyrmBodyEntity seg = (DullwyrmBodyEntity)((EntityType)ThedullingModEntities.DULLWYRM_BODY.get()).create(serverLevel);
               if (seg != null) {
                  Vec3 spawnPos = last.position().subtract(baseLook.scale(spacing));
                  seg.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, last.getYRot(), last.getXRot());
                  seg.setHeadId(this.getId());
                  seg.setParentId(last.getId());
                  seg.setSegmentIndex(++highestIndex);
                  serverLevel.addFreshEntity(seg);
                  last = seg;
               }
            }
         }
      }
   }

   private void updateCombatAI(LivingEntity target) {
      if (this.currentAttackId == 0) {
         this.orbiting = true;
         this.updateOrbitMovement(target);
         if (this.attackCooldownTicks <= 0) {
            this.chooseAndStartNextAttack(target);
         }
      } else {
         switch (this.currentAttackId) {
            case 1:
               this.tickAttackDullshot(target);
               break;
            case 2:
               this.tickAttackDullcubeRun(target);
               break;
            case 3:
               this.tickAttackApostleRun(target);
               break;
            case 4:
               this.tickAttackDebuffBeam(target);
               break;
            default:
               this.currentAttackId = 0;
               this.attackTicks = 0;
         }
      }
   }

   private void ensureOrbitParams(LivingEntity target) {
      if (!this.hasOrbitParams) {
         this.orbitRadius = 8.0 + this.random.nextDouble() * 4.0;
         this.orbitAngularSpeed = (float)(this.random.nextBoolean() ? 1 : -1) * (0.015F + this.random.nextFloat() * 0.02F);
         this.orbitAngle = this.random.nextFloat() * (float) (Math.PI * 2);
         this.orbitYOffset = 4.0 + this.random.nextDouble() * 3.0;
         this.orbitTilt = 1.0 + this.random.nextDouble() * 1.0;
         this.hasOrbitParams = true;
      }
   }

   private void updateOrbitMovement(LivingEntity target) {
      this.ensureOrbitParams(target);
      this.orbitAngle = this.orbitAngle + this.orbitAngularSpeed;
      Vec3 center = target.position().add(0.0, this.orbitYOffset, 0.0);
      double angle = (double)this.orbitAngle;
      double offsetX = Math.cos(angle) * this.orbitRadius;
      double offsetZ = Math.sin(angle) * this.orbitRadius;
      double yOffset = Math.sin(angle * 1.5) * this.orbitTilt;
      Vec3 desired = center.add(offsetX, yOffset, offsetZ);
      Vec3 current = this.position();
      Vec3 delta = desired.subtract(current);
      Vec3 newPos = current.add(delta.scale(0.12));
      this.moveToPositionWithRotation(current, newPos);
   }

   private void updateIdleOrbitMovement() {
      if (!this.hasLastAggroCenter || this.lastAggroCenter == null) {
         this.lastAggroCenter = this.position();
         this.hasLastAggroCenter = true;
      }

      this.ensureOrbitParams(null);
      this.orbitAngle = this.orbitAngle + this.orbitAngularSpeed;
      double centerX = this.lastAggroCenter.x;
      double centerZ = this.lastAggroCenter.z;
      double groundY = this.getGroundY(centerX, centerZ);
      double baseY = groundY + this.orbitYOffset;
      double angle = (double)this.orbitAngle;
      double offsetX = Math.cos(angle) * this.orbitRadius;
      double offsetZ = Math.sin(angle) * this.orbitRadius;
      double yOffset = Math.sin(angle * 1.5) * this.orbitTilt;
      Vec3 desired = new Vec3(centerX + offsetX, baseY + yOffset, centerZ + offsetZ);
      Vec3 current = this.position();
      Vec3 delta = desired.subtract(current);
      Vec3 newPos = current.add(delta.scale(0.12));
      this.moveToPositionWithRotation(current, newPos);
   }

   private double getGroundY(double x, double z) {
      if (this.level() instanceof ServerLevel serverLevel) {
         int var9 = Mth.floor(x);
         int iz = Mth.floor(z);
         int y = serverLevel.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var9, iz);
         return (double)y;
      } else {
         return this.getY();
      }
   }

   private void moveToPositionWithRotation(Vec3 oldPos, Vec3 newPos) {
      this.setPos(newPos.x, newPos.y, newPos.z);
      this.updateRotationFromMovement(oldPos, newPos);
   }

   private void updateRotationFromMovement(Vec3 oldPos, Vec3 newPos) {
      Vec3 diff = newPos.subtract(oldPos);
      if (!(diff.lengthSqr() < 1.0E-4)) {
         double horiz = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
         float yaw = (float)(Math.atan2(diff.z, diff.x) * (180.0 / Math.PI)) - 90.0F;
         float pitch = (float)(-Math.atan2(diff.y, horiz) * (180.0 / Math.PI));
         this.setYRot(yaw);
         this.setYHeadRot(yaw);
         this.setXRot(pitch);
         this.yRotO = yaw;
         this.yHeadRotO = yaw;
         this.xRotO = pitch;
      }
   }

   private void clearBlocksWhileMoving() {
      if (this.level() instanceof ServerLevel serverLevel) {
         AABB box = this.getBoundingBox().inflate(0.45);
         int minX = Mth.floor(box.minX);
         int minY = Mth.floor(box.minY);
         int minZ = Mth.floor(box.minZ);
         int maxX = Mth.floor(box.maxX);
         int maxY = Mth.floor(box.maxY);
         int maxZ = Mth.floor(box.maxZ);
         int broken = 0;

         for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
               for (int z = minZ; z <= maxZ; z++) {
                  if (broken >= 18) {
                     if (this.blockBreakParticleCooldown > 0) {
                        this.blockBreakParticleCooldown--;
                     }

                     return;
                  }

                  BlockPos pos = new BlockPos(x, y, z);
                  BlockState state = serverLevel.getBlockState(pos);
                  if (!state.isAir()
                     && !state.getFluidState().isSource()
                     && state.getFluidState().isEmpty()
                     && serverLevel.getBlockEntity(pos) == null
                     && !(state.getDestroySpeed(serverLevel, pos) < 0.0F)) {
                     serverLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                     broken++;
                     if (this.blockBreakParticleCooldown <= 0 && this.random.nextFloat() < 0.25F) {
                        serverLevel.sendParticles(
                           ParticleTypes.EXPLOSION, (double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 1, 0.05, 0.05, 0.05, 0.0
                        );
                        this.blockBreakParticleCooldown = 4;
                     }
                  }
               }
            }
         }

         if (this.blockBreakParticleCooldown > 0) {
            this.blockBreakParticleCooldown--;
         }
      }
   }

   private void chooseAndStartNextAttack(LivingEntity target) {
      int tries = 0;

      for (int candidate = this.nextAttackId; tries < 4; tries++) {
         if (this.canStartAttack(candidate, target)) {
            this.startAttack(candidate, target);
            this.nextAttackId = candidate % 4 + 1;
            return;
         }

         candidate = candidate % 4 + 1;
      }

      this.startAttack(1, target);
      this.nextAttackId = 2;
   }

   private boolean canStartAttack(int attackId, LivingEntity target) {
      return switch (attackId) {
         case 1 -> true;
         case 2 -> this.hasVerticalClearance(target, 15);
         case 3 -> this.apostleCooldownTicks <= 0 && this.hasVerticalClearance(target, 10);
         case 4 -> true;
         default -> false;
      };
   }

   private void startAttack(int attackId, LivingEntity target) {
      this.currentAttackId = attackId;
      this.attackTicks = 0;
      switch (attackId) {
         case 1:
         default:
            break;
         case 2:
         case 3:
            this.orbiting = false;
            break;
         case 4:
            this.orbiting = true;
      }
   }

   private void endCurrentAttack() {
      this.currentAttackId = 0;
      this.attackTicks = 0;
      this.attackCooldownTicks = 20;
      this.orbiting = true;
      this.hasOrbitParams = false;
   }

   private void tickAttackDullshot(LivingEntity target) {
      this.attackTicks++;
      this.updateOrbitMovement(target);
      if (this.attackTicks % 10 == 0 && this.hasLineOfSight(target) && this.level() instanceof ServerLevel serverLevel) {
         Projectile proj = null;
         if (((EntityType)ThedullingModEntities.DARK_ENERGY_PROJECTILE.get()).create(serverLevel) instanceof Projectile p) {
            proj = p;
         }

         if (proj != null) {
            Vec3 from = this.getEyePosition();
            Vec3 to = target.getEyePosition();
            Vec3 dir = to.subtract(from).normalize().scale(0.9);
            proj.setOwner(this);
            proj.setPos(from.x, from.y, from.z);
            proj.setDeltaMovement(dir);
            serverLevel.addFreshEntity(proj);
         }
      }

      if (this.attackTicks >= 100) {
         this.endCurrentAttack();
      }
   }

   private void tickAttackDullcubeRun(LivingEntity target) {
      this.attackTicks++;
      if (this.level() instanceof ServerLevel serverLevel) {
         Vec3 var14 = this.position();
         Vec3 targetPos = new Vec3(target.getX(), target.getY() + 10.0, target.getZ());
         Vec3 delta = targetPos.subtract(var14);
         if (delta.lengthSqr() > 1.0E-4) {
            Vec3 dir = delta.normalize();
            double speed = 0.4;
            Vec3 newPos = var14.add(dir.scale(speed));
            this.moveToPositionWithRotation(var14, newPos);
         }

         double dx = this.getX() - target.getX();
         double dz = this.getZ() - target.getZ();
         double horizDist = Math.sqrt(dx * dx + dz * dz);
         if (horizDist <= 1.0) {
            Vec3 from = new Vec3(this.getX(), this.getY(), this.getZ());
            Vec3 aimAt = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            NebulaChargeEntity.shootAt(serverLevel, this, from, aimAt, 1.4F);
            this.endCurrentAttack();
         }
      } else {
         this.endCurrentAttack();
      }
   }

   private void tickAttackApostleRun(LivingEntity target) {
      this.attackTicks++;
      if (this.level() instanceof ServerLevel serverLevel) {
         Vec3 var14 = this.position();
         Vec3 targetPos = new Vec3(target.getX(), target.getY() + 5.0, target.getZ());
         Vec3 delta = targetPos.subtract(var14);
         if (delta.lengthSqr() > 1.0E-4) {
            Vec3 dir = delta.normalize();
            double speed = 0.4;
            Vec3 newPos = var14.add(dir.scale(speed));
            this.moveToPositionWithRotation(var14, newPos);
         }

         double dx = this.getX() - target.getX();
         double dz = this.getZ() - target.getZ();
         double horizDist = Math.sqrt(dx * dx + dz * dz);
         if (horizDist <= 1.0) {
            for (int i = 0; i < 3; i++) {
               Entity apostle = ((EntityType)ThedullingModEntities.ROLLER.get()).create(serverLevel);
               if (apostle != null) {
                  apostle.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
                  serverLevel.addFreshEntity(apostle);
               }
            }

            this.apostleCooldownTicks = 200;
            this.endCurrentAttack();
         }
      } else {
         this.endCurrentAttack();
      }
   }

   private void tickAttackDebuffBeam(LivingEntity target) {
      this.attackTicks++;
      this.updateOrbitMovement(target);
      if (!(this.level() instanceof ServerLevel serverLevel)) {
         this.endCurrentAttack();
      } else {
         if (this.hasLineOfSight(target)) {
            Vec3 from = this.getEyePosition();
            Vec3 to = target.getEyePosition();
            Vec3 diff = to.subtract(from);
            double length = diff.length();
            if (length < 1.0E-4) {
               length = 1.0;
            }

            Vec3 step = diff.scale(1.0 / length);
            int particles = Mth.clamp((int)(length * 4.0), 8, 64);

            for (int i = 0; i <= particles; i++) {
               Vec3 p = from.add(step.scale((double)i * (length / (double)particles)));
               serverLevel.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            }

            NebulaChargeEntity.shootAt(serverLevel, this, from, target.getEyePosition(), 1.4F);
            serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, this.getSoundSource(), 1.0F, 1.0F);
            target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.ARMOR_CRUSH.get(), 300, 0));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 0));
            target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.PERSECUTED.get(), 600, 0));
            this.endCurrentAttack();
         }
      }
   }

   private boolean hasVerticalClearance(LivingEntity target, int blocksRequired) {
      Level level = this.level();
      BlockPos base = target.blockPosition();

      for (int i = 1; i <= blocksRequired; i++) {
         BlockPos checkPos = base.above(i);
         if (!level.isEmptyBlock(checkPos)) {
            BlockState state = level.getBlockState(checkPos);
            if (!state.getCollisionShape(level, checkPos).isEmpty()) {
               return false;
            }
         }
      }

      return true;
   }

   protected void tickDeath() {
      this.deathTime++;
      if (this.deathTime == 20) {
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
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

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.4);
      builder = builder.add(Attributes.MAX_HEALTH, 222.0);
      builder = builder.add(Attributes.ARMOR, 6.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 48.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 100.0);
   }
}
