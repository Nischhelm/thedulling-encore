package net.mcreator.thedulling.entity;

import java.util.List;
import net.mcreator.thedulling.ShockwaveManager;
import net.mcreator.thedulling.VfxWaveManager;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.world.DeathBeamManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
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

public class TheIncredidullEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(TheIncredidullEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(TheIncredidullEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(TheIncredidullEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private boolean swinging;
   private long lastSwing;
   private final ServerBossEvent bossInfo = new ServerBossEvent(this.getDisplayName(), BossBarColor.YELLOW, BossBarOverlay.PROGRESS);
   private TheIncredidullEntity.Ability current = TheIncredidullEntity.Ability.NONE;
   private int abilityTicks = 0;
   private long nextAbilityAt = 0L;
   private boolean enraged = false;
   private boolean awaitingSlam = false;
   private int gravitateTicks = 0;
   private boolean gravitateShoved = false;
   private boolean awaitingRectSlam = false;
   private boolean rectHasLeftGround = false;
   private Vec3 rectDir = Vec3.ZERO;
   private BlockPos rectSlamCenter = null;
   private boolean enrageDeathBeamTriggered = false;
   private int pendingGravBoulderTicks = 0;
   private int pendingGravBoulderTargetId = -1;
   private static final int GRAV_BOULDER_DELAY_TICKS = 8;
   private static final float ENRAGE_THRESHOLD = 300.0F;
   private static final int BASE_ABILITY_COOLDOWN = 100;
   private static final int ENRAGE_ABILITY_COOLDOWN = 60;
   private static final int SKY_TELEGRAPH_TICKS = 40;
   private static final int SKY_TELEGRAPH_TICKS_ENR = 30;
   private static final int GRAVITATE_TOTAL_TICKS = 100;
   private static final float HALF_WIDTH_SAFE = 1.5F;
   private boolean awakened = false;
   private static final int WAKE_SCAN_INTERVAL_TICKS = 40;
   private static final int IDLE_REGEN_INTERVAL_TICKS = 5;
   private static final float IDLE_REGEN_AMOUNT = 6.0F;

   public TheIncredidullEntity(SpawnEntity packet, Level world) {
      this((EntityType<TheIncredidullEntity>)ThedullingModEntities.THE_INCREDIDULL.get(), world);
   }

   public TheIncredidullEntity(EntityType<TheIncredidullEntity> type, Level world) {
      super(type, world);
      this.xpReward = 200;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
      this.setPersistenceRequired();
      this.setInvisible(true);
      this.bossInfo.setVisible(false);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "incredidullfinal");
   }

   public void setTexture(String t) {
      this.entityData.set(TEXTURE, t);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, false) {
         protected double getAttackReachSqr(LivingEntity e) {
            return 16.0;
         }
      });
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double d) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "incredidull"));
   }

   public void playStepSound(BlockPos pos, BlockState st) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullstomp")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putBoolean("Awakened", this.awakened);
      tag.putBoolean("Enraged", this.enraged);
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.awakened = tag.getBoolean("Awakened");
      this.enraged = tag.getBoolean("Enraged");
      this.setInvisible(!this.awakened);
      this.bossInfo.setVisible(this.awakened);
   }

   public boolean hurt(DamageSource src, float amount) {
      if (this.getTarget() == null) {
         Entity direct = src.getDirectEntity();
         if (direct instanceof Projectile) {
            this.playAttackAnimOnce();
            if (!this.level().isClientSide) {
               this.level()
                  .playSound(
                     null,
                     this.blockPosition(),
                     (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "item.shield.block")),
                     SoundSource.HOSTILE,
                     0.7F,
                     0.8F + this.random.nextFloat() * 0.4F
                  );
            }

            return false;
         }
      }

      if (src.getDirectEntity() instanceof ThrownPotion || src.getDirectEntity() instanceof AreaEffectCloud) {
         return false;
      } else if (src.is(DamageTypes.FALL)) {
         return false;
      } else if (src.is(DamageTypes.DROWN)) {
         return false;
      } else if (src.is(DamageTypes.EXPLOSION)) {
         return false;
      } else {
         return src.is(DamageTypes.IN_WALL) ? false : super.hurt(src, amount);
      }
   }

   private void playAttackAnimOnce() {
      this.animationprocedure = "attack";
   }

   public void startSeenByPlayer(ServerPlayer p) {
      super.startSeenByPlayer(p);
      this.bossInfo.addPlayer(p);
   }

   public void stopSeenByPlayer(ServerPlayer p) {
      super.stopSeenByPlayer(p);
      this.bossInfo.removePlayer(p);
   }

   public void customServerAiStep() {
      super.customServerAiStep();
      this.bossInfo.setProgress(this.getHealth() / this.getMaxHealth());
      if (!this.enraged && this.getHealth() <= 300.0F) {
         this.enraged = true;
         ((ServerLevel)this.level()).sendParticles(ParticleTypes.ANGRY_VILLAGER, this.getX(), this.getY() + 1.5, this.getZ(), 16, 0.6, 0.6, 0.6, 0.0);
         this.level()
            .playSound(
               null,
               this.blockPosition(),
               (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "church")),
               SoundSource.HOSTILE,
               1.0F,
               0.8F
            );
         if (!this.enrageDeathBeamTriggered && this.level() instanceof ServerLevel s) {
            this.enrageDeathBeamTriggered = true;
            this.scheduleEnrageDeathBeamTemplate(s);
         }
      }

      if (this.getTarget() == null) {
         if (this.awakened) {
            this.doIdleRapidRegen();
            this.getNavigation().stop();
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.3, 1.0, 0.3));
            this.current = TheIncredidullEntity.Ability.NONE;
            this.abilityTicks = 0;
            this.awaitingSlam = false;
            this.awaitingRectSlam = false;
            this.rectHasLeftGround = false;
            return;
         }

         this.tryWakeFromNearbyPlayer();
         if (this.getTarget() == null) {
            this.getNavigation().stop();
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.3, 1.0, 0.3));
            this.current = TheIncredidullEntity.Ability.NONE;
            this.abilityTicks = 0;
            this.awaitingSlam = false;
            this.awaitingRectSlam = false;
            this.rectHasLeftGround = false;
            return;
         }
      }

      long now = this.level().getGameTime();
      if (this.current == TheIncredidullEntity.Ability.NONE && now >= this.nextAbilityAt) {
         this.pickNextAbility();
      }

      switch (this.current) {
         case SKY_DROP_TELEGRAPH:
            this.tickSkyDropTelegraph();
            break;
         case SKY_DROP_FALL:
            this.tickSkyDropFall();
            break;
         case GRAVITATE:
            this.tickGravitate();
            break;
         case SPORE_VOLLEY:
            this.tickSporeVolley();
            break;
         case JUMP_RECT_SLAM:
            this.tickJumpRectSlam();
         case NONE:
      }

      if (this.enraged && now % 40L == 0L && this.random.nextFloat() < 0.35F) {
         this.trySpawnMinion();
      }
   }

   private void tryWakeFromNearbyPlayer() {
      if (!this.level().isClientSide) {
         if (!this.awakened) {
            if (this.tickCount % 40 == 0) {
               double range = this.getAttributeValue(Attributes.FOLLOW_RANGE);
               AABB box = this.getBoundingBox().inflate(range, 8.0, range);
               List<Player> players = this.level()
                  .getEntitiesOfClass(Player.class, box, px -> px != null && px.isAlive() && !px.isSpectator() && !px.isCreative());
               Player best = null;
               double bestDist = range * range;

               for (Player p : players) {
                  double d2 = this.distanceToSqr(p);
                  if (d2 <= bestDist) {
                     bestDist = d2;
                     best = p;
                  }
               }

               if (best != null) {
                  this.awakenAndAggro(best);
               }
            }
         }
      }
   }

   private void awakenAndAggro(Player player) {
      if (player != null && player.isAlive()) {
         if (!this.level().isClientSide) {
            this.awakened = true;
            this.setInvisible(false);
            this.bossInfo.setVisible(true);
            this.setTarget(player);
            this.setLastHurtByPlayer(player);
            this.current = TheIncredidullEntity.Ability.NONE;
            this.abilityTicks = 0;
            this.awaitingSlam = false;
            this.awaitingRectSlam = false;
            this.rectHasLeftGround = false;
            this.nextAbilityAt = this.level().getGameTime();
            this.level()
               .playSound(
                  null,
                  this.blockPosition(),
                  (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.warden.emerge")),
                  SoundSource.HOSTILE,
                  1.1F,
                  0.8F
               );
            this.startSkyDrop();
         }
      }
   }

   private void doIdleRapidRegen() {
      if (!(this.getHealth() >= this.getMaxHealth())) {
         if (this.tickCount % 5 == 0) {
            this.heal(6.0F);
         }
      }
   }

   private void startSkyDrop() {
      this.current = TheIncredidullEntity.Ability.SKY_DROP_TELEGRAPH;
      this.abilityTicks = this.enraged ? 30 : 40;
      this.getNavigation().stop();
   }

   private void tickSkyDropTelegraph() {
      LivingEntity target = this.getTarget();
      if (target != null && target.isAlive()) {
         if (this.abilityTicks % 5 == 0) {
            ServerLevel s = (ServerLevel)this.level();
            double cx = target.getX();
            double cy = target.getY() + 0.5;
            double cz = target.getZ();
            int particles = 24;
            double radius = 2.0;

            for (int i = 0; i < particles; i++) {
               double ang = (Math.PI * 2) * (double)i / (double)particles;
               double px = cx + Math.cos(ang) * radius;
               double pz = cz + Math.sin(ang) * radius;
               s.sendParticles(ParticleTypes.END_ROD, px, cy, pz, 1, 0.0, 0.0, 0.0, 0.0);
            }
         }

         if (this.abilityTicks == (this.enraged ? 30 : 40)) {
            this.level()
               .playSound(
                  null,
                  this.blockPosition(),
                  (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.enchantment_table.use")),
                  SoundSource.HOSTILE,
                  1.0F,
                  1.0F
               );
         }

         if (--this.abilityTicks <= 0) {
            Vec3 safe = this.pickSafeTeleportAbove(target, 10.0);
            if (safe != null) {
               this.teleportTo(safe.x, safe.y, safe.z);
               this.awaitingSlam = true;
               this.current = TheIncredidullEntity.Ability.SKY_DROP_FALL;
            } else {
               this.endAbilityCooldown();
            }
         }
      } else {
         this.endAbilityCooldown();
      }
   }

   private Vec3 pickSafeTeleportAbove(LivingEntity target, double up) {
      double tx = target.getX();
      double tz = target.getZ();
      double ty = target.getY() + up;
      Vec3[] candidates = new Vec3[8];
      candidates[0] = new Vec3(tx, ty, tz);
      double off = 1.7;
      int idx = 1;

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            if (dx != 0 || dz != 0) {
               if (idx >= candidates.length) {
                  break;
               }

               candidates[idx++] = new Vec3(tx + (double)dx * off, ty, tz + (double)dz * off);
            }
         }
      }

      for (Vec3 v : candidates) {
         AABB box = this.getDimensions(this.getPose()).makeBoundingBox(v.x, v.y, v.z);
         if (this.level().noCollision(this, box)) {
            return v;
         }
      }

      return null;
   }

   private void tickSkyDropFall() {
      if (this.onGround() && this.awaitingSlam) {
         this.awaitingSlam = false;
         this.doSquareSlam(3);
         this.endAbilityCooldown();
      }
   }

   private void doSquareSlam(int radius) {
      if (this.level() instanceof ServerLevel s) {
         BlockPos var11 = this.blockPosition();
         s.playSound(null, var11, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 1.0F);
         Vec3 impactOrigin = new Vec3((double)var11.getX() + 0.5, (double)var11.getY() + 0.2, (double)var11.getZ() + 0.5);
         VfxWaveManager.startAirWave(s, impactOrigin, 14.0, 45);
         this.scheduleShockwaveTemplate(s, impactOrigin);
         MutableBlockPos mp = new MutableBlockPos();

         for (int area = -radius; area <= radius; area++) {
            for (int dz = -radius; dz <= radius; dz++) {
               if (Math.abs(area) == radius || Math.abs(dz) == radius) {
                  mp.set(var11.getX() + area, var11.getY() - 1, var11.getZ() + dz);
                  BlockState shard = s.getBlockState(mp);
                  s.sendParticles(
                     new BlockParticleOption(ParticleTypes.BLOCK, shard),
                     (double)mp.getX() + 0.5,
                     (double)var11.getY(),
                     (double)mp.getZ() + 0.5,
                     12,
                     0.25,
                     0.1,
                     0.25,
                     0.2
                  );
               }
            }
         }

         AABB area = new AABB(var11).inflate((double)radius + 0.5, 0.5, (double)radius + 0.5);

         for (LivingEntity le : s.getEntitiesOfClass(LivingEntity.class, area, lex -> lex != this && lex.isAlive() && !lex.getTags().contains("dull"))) {
            le.hurt(this.damageSources().mobAttack(this), 10.0F);
            Vec3 out = new Vec3(le.getX() - this.getX(), 0.0, le.getZ() - this.getZ()).normalize().scale(0.6).add(0.0, 0.6, 0.0);
            le.push(out.x, out.y, out.z);
            le.hurtMarked = true;
         }
      }
   }

   private void startGravitate() {
      this.current = TheIncredidullEntity.Ability.GRAVITATE;
      this.gravitateTicks = 100;
      this.gravitateShoved = false;
      this.getNavigation().stop();
   }

   private void tickGravitate() {
      LivingEntity t = this.getTarget();
      if (t != null && t.isAlive()) {
         double d = (double)this.distanceTo(t);
         Vec3 to = this.position().subtract(t.position());
         double dist = Math.max(0.001, to.length());
         Vec3 dir = to.scale(1.0 / dist);
         double force = this.enraged ? 0.12 : 0.09;
         t.setDeltaMovement(t.getDeltaMovement().add(dir.scale(force)));
         t.hurtMarked = true;
         if (!this.gravitateShoved && d <= 4.0) {
            this.gravitateShoved = true;
            Vec3 away = t.position().subtract(this.position()).normalize();
            double shove = this.enraged ? 1.5 : 1.2;
            t.setDeltaMovement(t.getDeltaMovement().add(away.scale(shove).add(0.0, 0.35, 0.0)));
            t.hurtMarked = true;
            this.level()
               .playSound(
                  null,
                  this.blockPosition(),
                  (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.player.attack.knockback")),
                  SoundSource.HOSTILE,
                  0.9F,
                  0.9F
               );
            this.queueGravitateBoulder(t);
            this.endAbilityCooldown();
         } else {
            if (this.level() instanceof ServerLevel s && this.gravitateTicks % 6 == 0) {
               s.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY() + 1.2, this.getZ(), 6, 0.6, 0.6, 0.6, 0.1);
            }

            if (--this.gravitateTicks <= 0) {
               this.queueGravitateBoulder(t);
               this.endAbilityCooldown();
            }
         }
      } else {
         this.endAbilityCooldown();
      }
   }

   private void startSporeVolley() {
      this.current = TheIncredidullEntity.Ability.SPORE_VOLLEY;
      this.abilityTicks = 10;
      this.getNavigation().stop();
   }

   private void tickSporeVolley() {
      LivingEntity t = this.getTarget();
      if (t != null && t.isAlive()) {
         if (this.abilityTicks-- == 10) {
            this.level()
               .playSound(
                  null,
                  this.blockPosition(),
                  (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullshot")),
                  SoundSource.HOSTILE,
                  1.0F,
                  1.0F
               );
         }

         if (this.abilityTicks <= 0) {
            int count = this.enraged ? 4 : 3;
            this.fireSporeStraightAt(t);
            this.shootNebulaChargeAt(t);

            for (int i = 1; i < count; i++) {
               this.fireSporeStraightRandom();
            }

            this.endAbilityCooldown();
         }
      } else {
         this.endAbilityCooldown();
      }
   }

   private Vec3 hitboxCenter() {
      return new Vec3(this.getX(), this.getY() + (double)this.getBbHeight() * 0.5, this.getZ());
   }

   private void spawnAndShootSpore(Vec3 dir, float speed) {
      if (((EntityType)ThedullingModEntities.INCREDISPORE.get()).create(this.level()) instanceof IncredisporeEntity spore) {
         Vec3 center = this.hitboxCenter();
         Vec3 spawn = center.add(dir.normalize().scale(4.1));
         spore.setOwner(this);
         spore.moveTo(spawn.x, spawn.y, spawn.z, this.getYRot(), this.getXRot());
         this.level().addFreshEntity(spore);
         spore.shoot(dir.x, dir.y, dir.z, speed, 0.0F);
      }
   }

   private void fireSporeStraightAt(LivingEntity target) {
      Vec3 dir = target.getEyePosition().subtract(this.hitboxCenter()).normalize();
      this.spawnAndShootSpore(dir, 1.8F);
   }

   private void fireSporeStraightRandom() {
      float yaw = this.getYRot() + (this.random.nextFloat() * 120.0F - 60.0F);
      double yawRad = Math.toRadians((double)yaw);
      Vec3 dir = new Vec3((double)(-Mth.sin((float)yawRad)), 0.1, (double)Mth.cos((float)yawRad)).normalize();
      this.spawnAndShootSpore(dir, 1.6F);
   }

   private void startJumpRectSlam() {
      this.current = TheIncredidullEntity.Ability.JUMP_RECT_SLAM;
      this.getNavigation().stop();
      LivingEntity t = this.getTarget();
      if (t != null) {
         Vec3 to = new Vec3(t.getX() - this.getX(), 0.0, t.getZ() - this.getZ());
         this.rectDir = to.lengthSqr() > 1.0E-6
            ? to.normalize()
            : new Vec3((double)Mth.cos(this.getYRot() * (float) (Math.PI / 180.0)), 0.0, (double)Mth.sin(this.getYRot() * (float) (Math.PI / 180.0)))
               .normalize();
      } else {
         this.rectDir = new Vec3(1.0, 0.0, 0.0);
      }

      this.setDeltaMovement(this.getDeltaMovement().x, 0.95, this.getDeltaMovement().z);
      this.awaitingRectSlam = true;
      this.rectHasLeftGround = false;
      this.rectSlamCenter = null;
   }

   private void tickJumpRectSlam() {
      if (this.awaitingRectSlam) {
         if (!this.rectHasLeftGround && !this.onGround()) {
            this.rectHasLeftGround = true;
         }

         if (this.rectHasLeftGround && this.onGround()) {
            this.awaitingRectSlam = false;
            this.rectSlamCenter = this.blockPosition();
            this.doRectangleSlam(this.rectSlamCenter, this.rectDir, 5, 12);
            this.endAbilityCooldown();
         }
      }
   }

   private void doRectangleSlam(BlockPos center, Vec3 dirXZ, int width, int length) {
      if (this.level() instanceof ServerLevel s) {
         s.playSound(null, center, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 0.9F);
         Vec3 var22 = new Vec3((double)center.getX() + 0.5, (double)center.getY() + 0.2, (double)center.getZ() + 0.5);
         VfxWaveManager.startAirWave(s, var22, 16.0, 50);
         this.scheduleShockwaveTemplate(s, var22);
         Vec3 f = new Vec3(dirXZ.x, 0.0, dirXZ.z).normalize();
         Vec3 perp = new Vec3(-f.z, 0.0, f.x);
         int halfW = (width - 1) / 2;

         for (int big = 0; big <= length; big++) {
            Vec3 along = f.scale((double)big);

            for (int w = -halfW; w <= halfW; w++) {
               Vec3 side = perp.scale((double)w);
               double px = (double)center.getX() + 0.5 + along.x + side.x;
               double pz = (double)center.getZ() + 0.5 + along.z + side.z;
               int bx = Mth.floor(px);
               int bz = Mth.floor(pz);
               BlockPos bp = new BlockPos(bx, center.getY() - 1, bz);
               BlockState shard = s.getBlockState(bp);
               s.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, shard), px, (double)center.getY(), pz, 10, 0.2, 0.1, 0.2, 0.2);
            }
         }

         AABB big = new AABB(center).inflate((double)(length + 1), 1.0, (double)(length + 1));

         for (LivingEntity le : s.getEntitiesOfClass(LivingEntity.class, big, lex -> lex != this && lex.isAlive() && !lex.getTags().contains("dull"))) {
            Vec3 v = new Vec3(le.getX() - ((double)center.getX() + 0.5), 0.0, le.getZ() - ((double)center.getZ() + 0.5));
            double along = v.dot(f);
            double across = Math.abs(v.dot(perp));
            if (along >= 0.0 && along <= (double)length && across <= (double)(width - 1) / 2.0 + 0.6) {
               le.hurt(this.damageSources().mobAttack(this), 10.0F);
               Vec3 out = f.scale(0.75).add(0.0, 0.5, 0.0);
               le.push(out.x, out.y, out.z);
               le.hurtMarked = true;
            }
         }
      }
   }

   private void pickNextAbility() {
      int roll = this.random.nextInt(4);
      switch (roll) {
         case 0:
            this.startSkyDrop();
            break;
         case 1:
            this.startGravitate();
            break;
         case 2:
            this.startSporeVolley();
            break;
         default:
            this.startJumpRectSlam();
      }
   }

   private void endAbilityCooldown() {
      this.current = TheIncredidullEntity.Ability.NONE;
      this.abilityTicks = 0;
      this.gravitateTicks = 0;
      this.gravitateShoved = false;
      this.awaitingSlam = false;
      this.awaitingRectSlam = false;
      this.rectHasLeftGround = false;
      int cd = this.enraged ? 60 : 100;
      this.nextAbilityAt = this.level().getGameTime() + (long)cd;
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide && this.pendingGravBoulderTicks > 0) {
         this.pendingGravBoulderTicks--;
         if (this.pendingGravBoulderTicks == 0) {
            this.firePendingGravitateBoulder();
         }
      }

      if (this.enraged && this.level().getGameTime() % 12L == 0L && this.level() instanceof ServerLevel s) {
         s.sendParticles(ParticleTypes.ANGRY_VILLAGER, this.getX(), this.getY() + 1.5, this.getZ(), 1, 0.3, 0.3, 0.3, 0.0);
      }
   }

   public EntityDimensions getDimensions(Pose p) {
      return super.getDimensions(p).scale(1.0F);
   }

   public boolean canChangeDimensions() {
      return false;
   }

   protected void tickDeath() {
      this.deathTime++;
      if (this.deathTime == 20) {
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
   }

   private void trySpawnMinion() {
      if (this.level() instanceof ServerLevel s) {
         EntityType var15 = (EntityType)ThedullingModEntities.BUTCHER.get();
         EntityType hover = (EntityType)ThedullingModEntities.ROLLER.get();
         EntityType<?> pick = this.random.nextBoolean() ? var15 : hover;
         Vec3 spawn = null;

         for (int i = 0; i < 8 && spawn == null; i++) {
            double ang = this.random.nextDouble() * Math.PI * 2.0;
            double d = 3.0 + this.random.nextDouble() * 2.5;
            double x = this.getX() + Math.cos(ang) * d;
            double z = this.getZ() + Math.sin(ang) * d;
            spawn = this.findCheapStandableSpawnNear(s, x, z);
         }

         if (spawn != null) {
            if (pick.create(s) instanceof Mob m) {
               m.moveTo(spawn.x, spawn.y, spawn.z, this.random.nextFloat() * 360.0F, 0.0F);
               s.addFreshEntity(m);
            }
         }
      }
   }

   private void shootNebulaChargeAt(LivingEntity target) {
      if (this.level() instanceof ServerLevel s) {
         EntityType<? extends Projectile> type = (EntityType<? extends Projectile>)ThedullingModEntities.NEBULA_CHARGE.get();
         Projectile proj = (Projectile)type.create(s);
         if (proj != null) {
            Vec3 from = this.hitboxCenter();
            Vec3 to = target.getEyePosition();
            Vec3 dir = to.subtract(from).normalize();
            proj.setOwner(this);
            proj.moveTo(from.x, from.y, from.z, this.getYRot(), this.getXRot());
            proj.shoot(dir.x, dir.y, dir.z, 1.2F, 0.0F);
            s.addFreshEntity(proj);
         }
      }
   }

   private void queueGravitateBoulder(LivingEntity target) {
      if (target != null && target.isAlive()) {
         this.pendingGravBoulderTargetId = target.getId();
         this.pendingGravBoulderTicks = 8;
      }
   }

   private void firePendingGravitateBoulder() {
      if (this.level() instanceof ServerLevel s) {
         if (this.pendingGravBoulderTargetId >= 0) {
            if (s.getEntity(this.pendingGravBoulderTargetId) instanceof LivingEntity target && target.isAlive()) {
               EntityType<? extends Projectile> type = (EntityType<? extends Projectile>)ThedullingModEntities.DULLSTONE_BOULDER.get();
               Projectile proj = (Projectile)type.create(s);
               if (proj == null) {
                  this.pendingGravBoulderTargetId = -1;
                  return;
               }

               Vec3 from = this.hitboxCenter().add(0.0, 0.8, 0.0);
               Vec3 to = target.getEyePosition();
               Vec3 dir = to.subtract(from).normalize();
               proj.setOwner(this);
               proj.moveTo(from.x, from.y, from.z, this.getYRot(), this.getXRot());
               proj.shoot(dir.x, dir.y, dir.z, 1.15F, 0.0F);
               s.addFreshEntity(proj);
               this.pendingGravBoulderTargetId = -1;
               return;
            }

            this.pendingGravBoulderTargetId = -1;
         }
      }
   }

   private void scheduleShockwaveTemplate(ServerLevel s, Vec3 origin) {
      ShockwaveManager.start(
         s,
         origin,
         new ShockwaveManager.Settings()
            .sphereExpandTicks(6)
            .sphereImplodeTicks(5)
            .torusMaxRadius(32.0F)
            .ringThickness(4.5F)
            .torusExpandTicks(18)
            .torusFadeTicks(8)
            .damage(20.0F)
            .horizontalKnockback(1.0F)
            .verticalKnockback(1.45F)
            .angleDeg(0.0F)
            .rotationDeg(0.0F)
      );
   }

   private void scheduleEnrageDeathBeamTemplate(ServerLevel s) {
      int durationTicks = 120;
      int introTicks = 20;
      int fadeTicks = 10;
      double beamThickness = 1.0;
      float damagePerPulse = 2.0F;
      double maxRange = 24.0;
      double totalSpinDegrees = 360.0;
      double spinDegPerTick = totalSpinDegrees / (double)Math.max(1, durationTicks);
      Vec3 originOffset = new Vec3(0.0, (double)this.getBbHeight() * 0.65, 0.0);
      Vec3 initialOrigin = this.position().add(originOffset);
      DeathBeamManager.start(
         s,
         initialOrigin,
         new DeathBeamManager.Settings()
            .owner(this)
            .durationTicks(durationTicks)
            .introTicks(introTicks)
            .fadeTicks(fadeTicks)
            .beamThickness(beamThickness)
            .damagePerPulse(damagePerPulse)
            .maxRange(maxRange)
            .trackingSpeedDegPerTick(spinDegPerTick + 2.0)
            .branches(8)
            .branchAxis(DeathBeamManager.WORLD_UP)
            .initialDirection(DeathBeamManager.directionAtAngleFromAxis(DeathBeamManager.WORLD_UP, 90.0))
            .originController(DeathBeamManager.followEntity(this, originOffset))
            .directionController(DeathBeamManager.spinAroundAxis(DeathBeamManager.WORLD_UP, 90.0, spinDegPerTick))
      );
   }

   private Vec3 findCheapStandableSpawnNear(ServerLevel s, double x, double z) {
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);
      int startY = Mth.floor(this.getY()) + 2;
      int minY = Math.max(s.getMinBuildHeight() + 1, Mth.floor(this.getY()) - 6);

      for (int y = startY; y >= minY; y--) {
         BlockPos floorPos = new BlockPos(bx, y, bz);
         BlockState floor = s.getBlockState(floorPos);
         if (floor.blocksMotion()) {
            BlockPos above1 = floorPos.above();
            BlockPos above2 = above1.above();
            if (!s.getBlockState(above1).blocksMotion() && !s.getBlockState(above2).blocksMotion()) {
               return new Vec3((double)bx + 0.5, (double)y + 1.0, (double)bz + 0.5);
            }
         }
      }

      return null;
   }

   private PlayState movementPredicate(AnimationState<?> event) {
      if (this.animationprocedure.equals("empty")) {
         return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState<?> event) {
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

   public void setAnimation(String a) {
      this.entityData.set(ANIMATION, a);
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 4, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 4, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.3)
         .add(Attributes.MAX_HEALTH, 600.0)
         .add(Attributes.ARMOR, 12.0)
         .add(Attributes.ATTACK_DAMAGE, 16.0)
         .add(Attributes.FOLLOW_RANGE, 16.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
         .add(Attributes.ATTACK_KNOCKBACK, 30.0);
   }

   public static void init() {
      MinecraftForge.EVENT_BUS.register(new TheIncredidullEntity.BlockBreakAggroHandler());
   }

   private static enum Ability {
      NONE,
      SKY_DROP_TELEGRAPH,
      SKY_DROP_FALL,
      GRAVITATE,
      SPORE_VOLLEY,
      JUMP_RECT_SLAM;
   }

   public static class BlockBreakAggroHandler {
      @SubscribeEvent
      public void onBlockBreak(BreakEvent evt) {
         if (evt.getState().getBlock() == ThedullingModBlocks.DULLBLOOM.get()) {
            if (evt.getLevel() instanceof Level level && !level.isClientSide) {
               Player breaker = evt.getPlayer();
               if (breaker == null) {
                  return;
               }

               BlockPos p = evt.getPos();
               AABB box = new AABB(p).inflate(32.0, 32.0, 32.0);

               for (TheIncredidullEntity boss : level.getEntitiesOfClass(TheIncredidullEntity.class, box)) {
                  if (boss.getTarget() == null || !boss.getTarget().isAlive()) {
                     boss.setTarget(breaker);
                     boss.setLastHurtByPlayer(breaker);
                     level.playSound(
                        null,
                        boss.blockPosition(),
                        (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.warden.angry")),
                        SoundSource.HOSTILE,
                        0.7F,
                        1.0F
                     );
                  }
               }

               return;
            }
         }
      }
   }
}
