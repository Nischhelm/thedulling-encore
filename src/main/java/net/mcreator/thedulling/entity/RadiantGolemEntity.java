package net.mcreator.thedulling.entity;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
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
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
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

public class RadiantGolemEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(RadiantGolemEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(RadiantGolemEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(RadiantGolemEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(RadiantGolemEntity.class, EntityDataSerializers.INT);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private boolean swinging;
   private long lastSwing;
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final int FIRE_SECONDS = 4;
   private static final float HEAL_AMOUNT = 20.0F;
   private String prevAnim = "empty";

   public RadiantGolemEntity(SpawnEntity packet, Level world) {
      this((EntityType<RadiantGolemEntity>)ThedullingModEntities.RADIANT_GOLEM.get(), world);
   }

   public RadiantGolemEntity(EntityType<RadiantGolemEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "radiant11");
      this.entityData.define(MODE, 0);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   private RadiantGolemEntity.CommandMode getMode() {
      return RadiantGolemEntity.CommandMode.fromInt((Integer)this.entityData.get(MODE));
   }

   private void setMode(RadiantGolemEntity.CommandMode m) {
      this.entityData.set(MODE, m.ordinal());
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new RadiantGolemEntity.RadiantGolemDelayedMeleeGoal(this, 1.05, false, 20, 10, 10));
      this.goalSelector.addGoal(2, new RadiantGolemEntity.FollowNearestPlayerGoal(this, 1.0, 3.0, 10.0));
      this.goalSelector.addGoal(6, new RadiantGolemEntity.ModeAwareRandomStrollGoal(this, 0.8));
      this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(0, new HurtByTargetGoal(this) {
         public boolean canUse() {
            if (!super.canUse()) {
               return false;
            } else {
               LivingEntity a = this.mob.getLastHurtByMob();
               if (a == null || !a.isAlive()) {
                  return false;
               } else {
                  return a instanceof Player ? false : !(a instanceof RadiantGolemEntity);
               }
            }
         }
      });
      this.targetSelector
         .addGoal(
            1,
            new NearestAttackableTargetGoal<>(
               this,
               LivingEntity.class,
               20,
               true,
               false,
               e -> e != null
                     && e.isAlive()
                     && this.getMode() != RadiantGolemEntity.CommandMode.STAY
                     && !(e instanceof Player)
                     && !(e instanceof RadiantGolemEntity)
                     && e.getType().is(DULL_TAG)
            )
         );
      this.targetSelector
         .addGoal(
            2,
            new NearestAttackableTargetGoal<>(
               this,
               LivingEntity.class,
               20,
               true,
               false,
               e -> e != null
                     && e.isAlive()
                     && this.getMode() != RadiantGolemEntity.CommandMode.STAY
                     && !(e instanceof Player)
                     && !(e instanceof RadiantGolemEntity)
                     && this.hasValidPlayerNearby(24.0)
                     && e.getType().getCategory() == MobCategory.MONSTER
                     && this.enemyTargetsNearbyValidPlayer(e)
            )
         );
      this.targetSelector
         .addGoal(
            3,
            new NearestAttackableTargetGoal<>(
               this,
               LivingEntity.class,
               20,
               true,
               false,
               e -> e != null
                     && e.isAlive()
                     && this.getMode() != RadiantGolemEntity.CommandMode.STAY
                     && !(e instanceof Player)
                     && !(e instanceof RadiantGolemEntity)
                     && this.hasValidPlayerNearby(24.0)
                     && e.getType().getCategory() == MobCategory.MONSTER
                     && lastHurtTargetWasPlayer(e)
            )
         );
      this.targetSelector
         .addGoal(
            4,
            new NearestAttackableTargetGoal<>(
               this,
               LivingEntity.class,
               20,
               true,
               false,
               e -> e != null
                     && e.isAlive()
                     && this.getMode() != RadiantGolemEntity.CommandMode.STAY
                     && !(e instanceof Player)
                     && !(e instanceof RadiantGolemEntity)
                     && this.hasValidPlayerNearby(24.0)
                     && e.getType().getCategory() == MobCategory.MONSTER
                     && targetHasRecentlyHitByPlayer(e)
            )
         );
   }

   private static boolean isPlayer(Entity e) {
      return e instanceof Player;
   }

   private static boolean lastHurtTargetWasPlayer(LivingEntity e) {
      LivingEntity last = e.getLastHurtByMob();
      return last instanceof Player;
   }

   private static boolean targetHasRecentlyHitByPlayer(LivingEntity e) {
      LivingEntity victim = e.getLastHurtMob();
      return victim instanceof Player;
   }

   private boolean enemyTargetsNearbyValidPlayer(LivingEntity e) {
      if (e instanceof Mob m) {
         if (m.getTarget() instanceof Player p) {
            return !isValidGuardedPlayer(p) ? false : this.distanceToSqr(p) <= 576.0;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean canNormallyTargetForArrow(Entity entity) {
      if (!(entity instanceof LivingEntity living)) {
         return false;
      } else if (!living.isAlive()) {
         return false;
      } else if (living instanceof Player) {
         return false;
      } else if (living instanceof RadiantGolemEntity) {
         return false;
      } else if (this.isAlliedTo(living)) {
         return false;
      } else if (living == this.getTarget()) {
         return true;
      } else if (living.getType().is(DULL_TAG)) {
         return true;
      } else {
         LivingEntity lastAttacker = this.getLastHurtByMob();
         if (living == lastAttacker && !(living instanceof Player) && !(living instanceof RadiantGolemEntity)) {
            return true;
         } else if (this.getMode() == RadiantGolemEntity.CommandMode.STAY) {
            return false;
         } else if (living.getType().getCategory() != MobCategory.MONSTER) {
            return false;
         } else {
            return !this.hasValidPlayerNearby(24.0)
               ? false
               : this.enemyTargetsNearbyValidPlayer(living) || lastHurtTargetWasPlayer(living) || targetHasRecentlyHitByPlayer(living);
         }
      }
   }

   private boolean isShotBlockedByInvalidEntity(LivingEntity target) {
      if (target == null) {
         return true;
      } else {
         Vec3 start = this.getEyePosition();
         Vec3 end = target.getEyePosition();
         AABB box = this.getBoundingBox().expandTowards(end.subtract(start)).inflate(0.75);
         EntityHitResult hit = ProjectileUtil.getEntityHitResult(
            this.level(), this, start, end, box, entity -> entity != null && entity.isAlive() && entity != this
         );
         if (hit == null) {
            return false;
         } else {
            Entity first = hit.getEntity();
            return first == target ? false : !this.canNormallyTargetForArrow(first);
         }
      }
   }

   private void fireThoriumArrowAt(LivingEntity target) {
      if (this.level() instanceof ServerLevel sl) {
         if (target != null && target.isAlive()) {
            ThoriumArrowProjectileEntity arrow = new ThoriumArrowProjectileEntity(
               (EntityType<? extends ThoriumArrowProjectileEntity>)ThedullingModEntities.THORIUM_ARROW_PROJECTILE.get(), this, sl
            );
            double sx = this.getX();
            double sy = this.getEyeY() - 0.1;
            double sz = this.getZ();
            arrow.setPos(sx, sy, sz);
            Vec3 aim = target.getEyePosition();
            double dx = aim.x - sx;
            double dy = aim.y - sy;
            double dz = aim.z - sz;
            arrow.shoot(dx, dy, dz, 1.6F, 0.7F);
            arrow.setBaseDamage(2.0);
            arrow.setKnockback(0);
            arrow.setCritArrow(false);
            sl.addFreshEntity(arrow);
            sl.playSound(
               null,
               this.getX(),
               this.getY(),
               this.getZ(),
               SoundEvents.ARROW_SHOOT,
               SoundSource.HOSTILE,
               1.0F,
               1.0F + (this.getRandom().nextFloat() - 0.5F) * 0.2F
            );
         }
      }
   }

   public boolean canBeAffected(MobEffectInstance effectInstance) {
      return effectInstance != null && effectInstance.getEffect().getCategory() == MobEffectCategory.HARMFUL ? false : super.canBeAffected(effectInstance);
   }

   public void aiStep() {
      super.aiStep();
      if (!this.level().isClientSide && !this.getActiveEffects().isEmpty()) {
         for (MobEffectInstance inst : List.copyOf(this.getActiveEffects())) {
            if (inst.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
               this.removeEffect(inst.getEffect());
            }
         }
      }
   }

   public InteractionResult mobInteract(Player player, InteractionHand hand) {
      ItemStack main = player.getMainHandItem();
      ItemStack off = player.getOffhandItem();
      boolean mainIsAlloy = !main.isEmpty() && main.is((Item)ThedullingModItems.RADIANT_ALLOY.get());
      boolean offIsAlloy = !off.isEmpty() && off.is((Item)ThedullingModItems.RADIANT_ALLOY.get());
      if (!mainIsAlloy && !offIsAlloy) {
         if (player.isShiftKeyDown()) {
            if (!this.level().isClientSide) {
               RadiantGolemEntity.CommandMode next = RadiantGolemEntity.CommandMode.fromInt(this.getMode().ordinal() + 1);
               this.setMode(next);
               switch (next) {
                  case FOLLOW:
                     player.displayClientMessage(Component.literal("Radiant Golem set to: FOLLOW"), true);
                     break;
                  case STAY:
                     this.getNavigation().stop();
                     player.displayClientMessage(Component.literal("Radiant Golem set to: STAY"), true);
                     break;
                  case WANDER:
                     player.displayClientMessage(Component.literal("Radiant Golem set to: WANDER"), true);
               }
            }

            return InteractionResult.sidedSuccess(this.level().isClientSide);
         } else {
            return super.mobInteract(player, hand);
         }
      } else if (!this.level().isClientSide) {
         float cur = this.getHealth();
         float max = this.getMaxHealth();
         if (cur >= max - 0.001F) {
            player.displayClientMessage(Component.literal("Radiant Golem is fully repaired."), true);
            return InteractionResult.SUCCESS;
         } else {
            ItemStack stack = mainIsAlloy ? main : off;
            float newHp = Math.min(max, cur + 20.0F);
            this.setHealth(newHp);
            if (!player.getAbilities().instabuild) {
               stack.shrink(1);
            }

            this.playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0F, 1.0F);
            if (newHp >= max - 0.001F && this.level() instanceof ServerLevel sl) {
               sl.sendParticles(
                  ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + (double)this.getBbHeight() * 0.6, this.getZ(), 18, 0.35, 0.45, 0.35, 0.12
               );
            }

            return InteractionResult.SUCCESS;
         }
      } else {
         return InteractionResult.sidedSuccess(true);
      }
   }

   public boolean isAlliedTo(Entity other) {
      if (other instanceof Player) {
         return true;
      } else {
         return other instanceof RadiantGolemEntity ? true : super.isAlliedTo(other);
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.getEntity() instanceof Player) {
         return super.hurt(source, amount);
      } else if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.getDirectEntity() instanceof AreaEffectCloud) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else {
         return source.is(DamageTypes.DROWN) ? false : super.hurt(source, amount);
      }
   }

   public boolean doHurtTarget(Entity victim) {
      if (victim == null) {
         return false;
      } else if (victim instanceof RadiantGolemEntity) {
         return false;
      } else if (this.isAlliedTo(victim)) {
         return false;
      } else {
         boolean hit = super.doHurtTarget(victim);
         if (hit && victim instanceof LivingEntity le) {
            le.setSecondsOnFire(4);
         }

         return hit;
      }
   }

   private static boolean isValidGuardedPlayer(Player p) {
      return p != null && p.isAlive() && !p.isSpectator() && !p.getAbilities().instabuild;
   }

   private boolean hasValidPlayerNearby(double radius) {
      return !this.level()
         .getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(radius, radius * 0.5, radius), RadiantGolemEntity::isValidGuardedPlayer)
         .isEmpty();
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double d) {
      return false;
   }

   public void playStepSound(BlockPos pos, BlockState state) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.iron_golem.step")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.iron_golem.hurt"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.iron_golem.death"));
   }

   public void addAdditionalSaveData(CompoundTag nbt) {
      super.addAdditionalSaveData(nbt);
      nbt.putString("Texture", this.getTexture());
      nbt.putInt("Mode", (Integer)this.entityData.get(MODE));
   }

   public void readAdditionalSaveData(CompoundTag nbt) {
      super.readAdditionalSaveData(nbt);
      if (nbt.contains("Texture")) {
         this.setTexture(nbt.getString("Texture"));
      }

      if (nbt.contains("Mode")) {
         this.entityData.set(MODE, nbt.getInt("Mode"));
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p) {
      return super.getDimensions(p).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.3)
         .add(Attributes.MAX_HEALTH, 90.0)
         .add(Attributes.ARMOR, 9.0)
         .add(Attributes.ATTACK_DAMAGE, 20.0)
         .add(Attributes.FOLLOW_RANGE, 24.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
         .add(Attributes.ATTACK_KNOCKBACK, 2.0);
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

      if (this.swinging && this.lastSwing + 20L <= this.level().getGameTime()) {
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 0, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static enum CommandMode {
      FOLLOW,
      STAY,
      WANDER;

      public static RadiantGolemEntity.CommandMode fromInt(int i) {
         return values()[Math.floorMod(i, values().length)];
      }
   }

   private static class FollowNearestPlayerGoal extends Goal {
      private final RadiantGolemEntity mob;
      private final double speed;
      private final double stopDist;
      private final double startDist;
      @Nullable
      private Player target;

      public FollowNearestPlayerGoal(RadiantGolemEntity mob, double speed, double stopDist, double startDist) {
         this.mob = mob;
         this.speed = speed;
         this.stopDist = stopDist;
         this.startDist = startDist;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (this.mob.getMode() != RadiantGolemEntity.CommandMode.FOLLOW) {
            return false;
         } else {
            this.target = this.nearestValidPlayer();
            return this.target != null && (double)this.mob.distanceTo(this.target) > this.startDist;
         }
      }

      public boolean canContinueToUse() {
         return this.mob.getMode() == RadiantGolemEntity.CommandMode.FOLLOW
            && this.target != null
            && RadiantGolemEntity.isValidGuardedPlayer(this.target)
            && (double)this.mob.distanceTo(this.target) > this.stopDist;
      }

      public void tick() {
         if (this.target != null) {
            this.mob.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
            if ((double)this.mob.distanceTo(this.target) > this.stopDist) {
               this.mob.getNavigation().moveTo(this.target, this.speed);
            } else {
               this.mob.getNavigation().stop();
            }
         }
      }

      public void stop() {
         this.target = null;
         this.mob.getNavigation().stop();
      }

      @Nullable
      private Player nearestValidPlayer() {
         List<Player> players = this.mob
            .level()
            .getEntitiesOfClass(Player.class, this.mob.getBoundingBox().inflate(20.0, 10.0, 20.0), RadiantGolemEntity::isValidGuardedPlayer);
         if (players.isEmpty()) {
            return null;
         } else {
            players.sort(Comparator.comparingDouble(this.mob::distanceToSqr));
            return players.get(0);
         }
      }
   }

   private static class ModeAwareRandomStrollGoal extends RandomStrollGoal {
      private final RadiantGolemEntity mob;

      public ModeAwareRandomStrollGoal(RadiantGolemEntity mob, double speed) {
         super(mob, speed);
         this.mob = mob;
      }

      public boolean canUse() {
         return this.mob.getMode() == RadiantGolemEntity.CommandMode.WANDER && super.canUse();
      }

      public boolean canContinueToUse() {
         return this.mob.getMode() == RadiantGolemEntity.CommandMode.WANDER && super.canContinueToUse();
      }
   }

   private static class RadiantGolemDelayedMeleeGoal extends Goal {
      private final RadiantGolemEntity mob;
      private final double speed;
      private final boolean longMemory;
      private final int animTicks;
      private final int hitTick;
      private final int cooldownTicks;
      private int animTick = 0;
      private int cooldown = 0;
      private int arrowCooldown = 0;
      private boolean inAttack = false;
      private boolean didHit = false;
      private static final double ATTACK_START_REACH_SQR = 12.25;
      private static final double HIT_REACH_SQR = 16.0;

      private RadiantGolemDelayedMeleeGoal(RadiantGolemEntity mob, double speed, boolean longMemory, int animTicks, int hitTick, int cooldownTicks) {
         this.mob = mob;
         this.speed = speed;
         this.longMemory = longMemory;
         this.animTicks = Math.max(1, animTicks);
         this.hitTick = Mth.clamp(hitTick, 0, this.animTicks);
         this.cooldownTicks = Math.max(0, cooldownTicks);
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            return this.mob.getMode() == RadiantGolemEntity.CommandMode.STAY ? this.mob.distanceToSqr(target) <= 36.0 : true;
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.mob.getTarget();
         if (target == null || !target.isAlive()) {
            return false;
         } else if (this.inAttack) {
            return true;
         } else if (this.mob.getMode() == RadiantGolemEntity.CommandMode.STAY) {
            return this.mob.distanceToSqr(target) <= 49.0;
         } else {
            return this.longMemory ? true : !this.mob.getNavigation().isDone() || this.mob.distanceToSqr(target) <= 12.25;
         }
      }

      public void start() {
         this.animTick = 0;
         this.cooldown = 0;
         this.arrowCooldown = 10 + this.mob.getRandom().nextInt(10);
         this.inAttack = false;
         this.didHit = false;
         this.mob.setAggressive(true);
      }

      public void stop() {
         this.animTick = 0;
         this.inAttack = false;
         this.didHit = false;
         this.mob.setAggressive(false);
         this.mob.getNavigation().stop();
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.setAggressive(true);
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.cooldown > 0) {
               this.cooldown--;
            }

            this.tickSpectralArrowSupport(target);
            if (this.inAttack) {
               this.tickDelayedAttack(target);
            } else {
               if (this.mob.getMode() == RadiantGolemEntity.CommandMode.STAY) {
                  this.mob.getNavigation().stop();
               } else {
                  this.mob.getNavigation().moveTo(target, this.speed);
               }

               if (this.cooldown <= 0 && this.mob.distanceToSqr(target) <= 12.25) {
                  this.startDelayedAttack();
               }
            }
         }
      }

      private void startDelayedAttack() {
         this.inAttack = true;
         this.animTick = 0;
         this.didHit = false;
         this.mob.getNavigation().stop();
         this.mob.swing(InteractionHand.MAIN_HAND);
      }

      private void tickDelayedAttack(LivingEntity target) {
         this.animTick++;
         this.mob.getNavigation().stop();
         if (!this.didHit && this.animTick >= this.hitTick) {
            if (target.isAlive() && this.mob.distanceToSqr(target) <= 16.0) {
               this.mob.doHurtTarget(target);
            }

            this.didHit = true;
         }

         if (this.animTick >= this.animTicks) {
            this.inAttack = false;
            this.animTick = 0;
            this.didHit = false;
            this.cooldown = this.cooldownTicks;
         }
      }

      private void tickSpectralArrowSupport(LivingEntity target) {
         if (this.arrowCooldown > 0) {
            this.arrowCooldown--;
         } else if (!this.mob.hasLineOfSight(target)) {
            this.arrowCooldown = 8;
         } else if (this.mob.isShotBlockedByInvalidEntity(target)) {
            this.arrowCooldown = 8;
         } else {
            this.mob.fireThoriumArrowAt(target);
            this.arrowCooldown = 30 + this.mob.getRandom().nextInt(21);
         }
      }
   }
}
