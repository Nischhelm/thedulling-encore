package net.mcreator.thedulling.entity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.mcreator.thedulling.DestroyerDelayedMeleeGoal;
import net.mcreator.thedulling.DullingChargeSystem;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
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
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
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

public class KaiserEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(KaiserEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(KaiserEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(KaiserEntity.class, EntityDataSerializers.STRING);
   private static final EntityDataAccessor<Long> DATA_DANCE_UNTIL = SynchedEntityData.defineId(KaiserEntity.class, EntityDataSerializers.LONG);
   private static final EntityDataAccessor<Integer> DATA_DANCE_SOUND_OWNER = SynchedEntityData.defineId(KaiserEntity.class, EntityDataSerializers.INT);
   private static final int DEFAULT_DANCE_TICKS = 600;
   private static final int ALLY_KILL_BONUS_TICKS = 300;
   private static final int DANCE_EFFECT_TICKS = 40;
   private static final double DANCE_AURA_RADIUS = 9.0;
   private static final double DANCE_LINK_RADIUS = 16.0;
   private static final double ALLY_KILL_CONTRIBUTION_RADIUS = 16.0;
   private static final double LAST_TARGET_VICTORY_SCAN_RADIUS = 32.0;
   private static final int KAISER_CHARGE_SPEND_COOLDOWN_TICKS = 40;
   private int kaiserChargePoints = 0;
   private int kaiserChargeSpendCooldown = 0;
   private static final int CHOIR_FREEZE_MIN_REMAINING_TICKS = 20;
   private int danceFreezeRemainingTicks = -1;
   private final Set<UUID> contributingChoirs = new HashSet<>();
   private static final int TEAL_R = 0;
   private static final int TEAL_G = 220;
   private static final int TEAL_B = 210;
   private static final float NEBULA_SPEED = 0.85F;
   private static final double NEBULA_MIN_FIRE_DISTANCE = 5.0;
   private static final double NEBULA_MIN_FIRE_DISTANCE_SQR = 25.0;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private long lastSwing;
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private UUID lastTargetUuid = null;
   private int projectileCooldown = 20;

   public KaiserEntity(SpawnEntity packet, Level world) {
      this((EntityType<KaiserEntity>)ThedullingModEntities.KAISER.get(), world);
   }

   public KaiserEntity(EntityType<KaiserEntity> type, Level world) {
      super(type, world);
      this.xpReward = 30;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "kaiser1");
      this.entityData.define(DATA_DANCE_UNTIL, 0L);
      this.entityData.define(DATA_DANCE_SOUND_OWNER, -1);
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public long getDanceUntil() {
      return (Long)this.entityData.get(DATA_DANCE_UNTIL);
   }

   public int getDanceSoundOwnerId() {
      return (Integer)this.entityData.get(DATA_DANCE_SOUND_OWNER);
   }

   public boolean isDancing() {
      return this.isAlive() && this.level() != null && this.level().getGameTime() < this.getDanceUntil();
   }

   public boolean shouldPlayDanceMusicClient() {
      return this.isDancing() && this.getDanceSoundOwnerId() == this.getId();
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      int ANIM_TICKS = 30;
      int HIT_TICK = 25;
      int COOLDOWN_TICKS = 40;
      this.goalSelector.addGoal(0, new KaiserEntity.KaiserDanceGoal(this));
      this.goalSelector.addGoal(1, new KaiserEntity.KaiserNebulaVolleyGoal(this));
      this.goalSelector.addGoal(2, new DestroyerDelayedMeleeGoal(this, 0.6, false, 30, 25, 40));
      this.goalSelector.addGoal(4, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class[0]));
      this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, entity -> {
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

            return !isDullStatic(entity);
         }
      }));
   }

   public boolean doHurtTarget(Entity target) {
      if (this.isDancing()) {
         return false;
      } else {
         boolean hit = super.doHurtTarget(target);
         if (hit && target instanceof LivingEntity living) {
            this.applyOrRefresh(living, (MobEffect)ThedullingModMobEffects.ARMOR_CRUSH.get(), 300, 0);
            this.applyOrRefresh(living, (MobEffect)ThedullingModMobEffects.BLEEDING.get(), 600, 0);
            if (!living.isAlive()) {
               this.triggerDanceVictory(600, true);
            }
         }

         return hit;
      }
   }

   private void applyOrRefresh(LivingEntity target, MobEffect effect, int ticks, int amplifier) {
      MobEffectInstance cur = target.getEffect(effect);
      if (cur == null || cur.getAmplifier() < amplifier || cur.getDuration() <= ticks / 2) {
         target.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, false, false), this);
      }
   }

   public void aiStep() {
      super.aiStep();
      if (!this.level().isClientSide) {
         this.noteCurrentTarget();
         this.tickDanceServer();
      }
   }

   private void noteCurrentTarget() {
      LivingEntity target = this.getTarget();
      if (target != null && target.isAlive() && !isDullStatic(target)) {
         this.lastTargetUuid = target.getUUID();
      }
   }

   private void tickDanceServer() {
      if (this.isDancing()) {
         this.maintainChoirFrozenDanceSession();
         this.getNavigation().stop();
         this.setTarget(null);
         this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
         this.zza = 0.0F;
         this.xxa = 0.0F;
         this.applyDanceAura();
         if (this.tickCount % 5 == 0 && this.level() instanceof ServerLevel server) {
            spawnBlueNote(server, this, 1.25);
         }
      } else {
         if (this.getDanceSoundOwnerId() != -1) {
            this.entityData.set(DATA_DANCE_SOUND_OWNER, -1);
         }

         this.danceFreezeRemainingTicks = -1;
         this.contributingChoirs.clear();
      }
   }

   private void applyDanceAura() {
      if (this.level() instanceof ServerLevel server) {
         double var10 = ArchonEntity.getKaiserDanceAuraRadius(server, this, 9.0);
         AABB box = this.getBoundingBox().inflate(var10);
         List<LivingEntity> allies = server.getEntitiesOfClass(LivingEntity.class, box, allyx -> allyx.isAlive() && isDullStatic(allyx));

         for (LivingEntity ally : allies) {
            boolean var10000;
            label38: {
               if (ally instanceof KaiserEntity kaiser && kaiser.isDancing()) {
                  var10000 = true;
                  break label38;
               }

               var10000 = false;
            }

            boolean dancingKaiser = var10000;
            if (ally != this && !dancingKaiser) {
               this.applyOrRefresh(ally, MobEffects.MOVEMENT_SPEED, 40, 1);
               this.applyOrRefresh(ally, MobEffects.REGENERATION, 40, 1);
               this.applyOrRefresh(ally, MobEffects.DAMAGE_RESISTANCE, 40, 1);
            } else {
               this.applyOrRefresh(ally, MobEffects.DAMAGE_RESISTANCE, 40, 3);
            }

            if (ally instanceof ChoirEntity choir) {
               this.registerContributingChoir(choir);
            }

            if (this.tickCount % 10 == 0) {
               spawnBlueNote(server, ally, (double)ally.getBbHeight() + 0.25);
            }
         }

         this.tickKaiserChargeSpending(server, var10, allies);
      }
   }

   public int getKaiserChargePoints() {
      return this.kaiserChargePoints;
   }

   public void addKaiserChargePoints(int amount) {
      if (amount > 0) {
         this.kaiserChargePoints = Math.max(0, this.kaiserChargePoints + amount);
      }
   }

   public boolean consumeKaiserChargePoint() {
      if (this.kaiserChargePoints <= 0) {
         return false;
      } else {
         this.kaiserChargePoints--;
         return true;
      }
   }

   private void tickKaiserChargeSpending(ServerLevel server, double auraRadius, List<LivingEntity> allies) {
      if (this.kaiserChargeSpendCooldown > 0) {
         this.kaiserChargeSpendCooldown--;
      }

      if (this.kaiserChargePoints > 0) {
         if (this.kaiserChargeSpendCooldown <= 0) {
            LivingEntity ally = this.findBestKaiserChargeRecipient(auraRadius, allies);
            if (ally != null) {
               DullingChargeSystem.addCharge(ally);
               this.playKaiserChargeSound(server, ally);
               this.kaiserChargePoints--;
               this.kaiserChargeSpendCooldown = 40;
            }
         }
      }
   }

   private LivingEntity findBestKaiserChargeRecipient(double auraRadius, List<LivingEntity> allies) {
      if (allies != null && !allies.isEmpty()) {
         double radiusSqr = auraRadius * auraRadius;
         LivingEntity best = null;
         double bestDist = radiusSqr;

         for (LivingEntity ally : allies) {
            if (this.isValidKaiserChargeRecipient(ally, radiusSqr)) {
               double dist = this.distanceToSqr(ally);
               if (dist <= bestDist) {
                  best = ally;
                  bestDist = dist;
               }
            }
         }

         return best;
      } else {
         return null;
      }
   }

   private boolean isValidKaiserChargeRecipient(LivingEntity ally, double radiusSqr) {
      if (ally != null && ally != this && ally.isAlive()) {
         if (this.distanceToSqr(ally) > radiusSqr) {
            return false;
         } else {
            return !DullingChargeSystem.isDullingUnit(ally) ? false : !DullingChargeSystem.isCharged(ally);
         }
      } else {
         return false;
      }
   }

   private void playKaiserChargeSound(ServerLevel server, LivingEntity ally) {
      if (server != null && ally != null) {
         SoundEvent electricSound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "electricity"));
         if (electricSound != null) {
            server.playSound(
               null,
               ally.getX(),
               ally.getY() + (double)ally.getBbHeight() * 0.5,
               ally.getZ(),
               electricSound,
               ally.getSoundSource(),
               1.25F,
               0.85F + this.getRandom().nextFloat() * 0.3F
            );
         }
      }
   }

   private static void spawnBlueNote(ServerLevel server, Entity entity, double yOffset) {
      server.sendParticles(ParticleTypes.NOTE, entity.getX(), entity.getY() + yOffset, entity.getZ(), 0, 0.6, 0.0, 0.0, 1.0);
   }

   private void spawnGreenContributionParticles() {
      if (this.level() instanceof ServerLevel server) {
         server.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.1, this.getZ(), 18, 0.45, 0.45, 0.45, 0.05);
      }
   }

   private void triggerDanceVictory(int ticksToAdd) {
      this.triggerDanceVictory(ticksToAdd, false);
   }

   private void triggerDanceVictory(int ticksToAdd, boolean grantChargePoint) {
      if (this.level() instanceof ServerLevel server) {
         List<KaiserEntity> group = collectLinkedKaisers(server, this);
         int ownerId = chooseDanceSoundOwner(group, this.getId());

         for (KaiserEntity kaiser : group) {
            kaiser.addDanceTimeLocal(ticksToAdd, ownerId);
            if (grantChargePoint) {
               kaiser.addKaiserChargePoints(1);
            }
         }
      }
   }

   private void addDanceContribution(int ticksToAdd) {
      if (this.isDancing()) {
         this.triggerDanceVictory(ticksToAdd, true);
         this.spawnGreenContributionParticles();
      }
   }

   private void addDanceTimeLocal(int ticksToAdd, int soundOwnerId) {
      long now = this.level().getGameTime();
      int add = Math.max(1, ticksToAdd);
      long newEnd;
      if (this.danceFreezeRemainingTicks > 0 && !this.contributingChoirs.isEmpty()) {
         this.danceFreezeRemainingTicks += add;
         newEnd = now + (long)this.danceFreezeRemainingTicks;
      } else {
         long currentEnd = this.getDanceUntil();
         long base = Math.max(now, currentEnd);
         newEnd = base + (long)add;
      }

      this.entityData.set(DATA_DANCE_UNTIL, newEnd);
      this.entityData.set(DATA_DANCE_SOUND_OWNER, soundOwnerId);
      DullingChargeSystem.addCharge(this);
      this.getNavigation().stop();
      this.setTarget(null);
   }

   private static int chooseDanceSoundOwner(List<KaiserEntity> group, int fallbackId) {
      for (KaiserEntity kaiser : group) {
         int owner = kaiser.getDanceSoundOwnerId();
         if (kaiser.isDancing() && owner > 0) {
            return owner;
         }
      }

      return fallbackId;
   }

   private static List<KaiserEntity> collectLinkedKaisers(ServerLevel server, KaiserEntity origin) {
      List<KaiserEntity> result = new ArrayList<>();
      Set<UUID> seen = new HashSet<>();
      ArrayDeque<KaiserEntity> queue = new ArrayDeque<>();
      queue.add(origin);
      seen.add(origin.getUUID());

      while (!queue.isEmpty()) {
         KaiserEntity current = queue.removeFirst();
         result.add(current);
         AABB box = current.getBoundingBox().inflate(16.0);

         for (KaiserEntity kaiser : server.getEntitiesOfClass(KaiserEntity.class, box, kaiserx -> kaiserx.isAlive() && !kaiserx.isRemoved())) {
            if (seen.add(kaiser.getUUID())) {
               queue.addLast(kaiser);
            }
         }
      }

      return result;
   }

   public void onBuffedByChoir(ChoirEntity choir) {
      if (this.level() instanceof ServerLevel && choir != null && choir.isAlive() && this.isAlive()) {
         if (!this.isDancing()) {
            this.triggerDanceVictory(600);
         }

         this.registerContributingChoir(choir);
      }
   }

   private void registerContributingChoir(ChoirEntity choir) {
      if (this.level() instanceof ServerLevel server && choir != null && choir.isAlive() && this.isAlive()) {
         List<KaiserEntity> group = collectLinkedKaisers(server, this);
         if (group.isEmpty()) {
            return;
         }

         long now = this.level().getGameTime();
         int maxRemaining = 20;

         for (KaiserEntity kaiser : group) {
            int remaining = (int)Math.max(0L, kaiser.getDanceUntil() - now);
            if (kaiser.danceFreezeRemainingTicks > remaining) {
               remaining = kaiser.danceFreezeRemainingTicks;
            }

            maxRemaining = Math.max(maxRemaining, remaining);
         }

         int fallbackOwner = this.getDanceSoundOwnerId() > 0 ? this.getDanceSoundOwnerId() : this.getId();
         int ownerId = chooseDanceSoundOwner(group, fallbackOwner);
         UUID choirId = choir.getUUID();

         for (KaiserEntity kaiser : group) {
            kaiser.contributingChoirs.add(choirId);
            kaiser.danceFreezeRemainingTicks = maxRemaining;
            kaiser.entityData.set(DATA_DANCE_UNTIL, now + (long)maxRemaining);
            kaiser.entityData.set(DATA_DANCE_SOUND_OWNER, ownerId);
         }

         return;
      }
   }

   private void maintainChoirFrozenDanceSession() {
      if (this.level() instanceof ServerLevel server) {
         List<KaiserEntity> group = collectLinkedKaisers(server, this);
         if (!group.isEmpty()) {
            Set<UUID> livingChoirs = new HashSet<>();

            for (KaiserEntity kaiser : group) {
               for (UUID choirId : kaiser.contributingChoirs) {
                  Entity entity = server.getEntity(choirId);
                  if (entity instanceof ChoirEntity) {
                     ChoirEntity choir = (ChoirEntity)entity;
                     if (choir.isAlive() && !choir.isRemoved()) {
                        livingChoirs.add(choirId);
                     }
                  }
               }
            }

            if (livingChoirs.isEmpty()) {
               for (KaiserEntity kaiser : group) {
                  kaiser.contributingChoirs.clear();
                  kaiser.danceFreezeRemainingTicks = -1;
               }
            } else {
               long now = this.level().getGameTime();
               int maxRemaining = 20;

               for (KaiserEntity kaiser : group) {
                  int remaining = (int)Math.max(0L, kaiser.getDanceUntil() - now);
                  if (kaiser.danceFreezeRemainingTicks > remaining) {
                     remaining = kaiser.danceFreezeRemainingTicks;
                  }

                  maxRemaining = Math.max(maxRemaining, remaining);
               }

               int fallbackOwner = this.getDanceSoundOwnerId() > 0 ? this.getDanceSoundOwnerId() : this.getId();
               int ownerId = chooseDanceSoundOwner(group, fallbackOwner);

               for (KaiserEntity kaiser : group) {
                  kaiser.contributingChoirs.clear();
                  kaiser.contributingChoirs.addAll(livingChoirs);
                  kaiser.danceFreezeRemainingTicks = maxRemaining;
                  kaiser.entityData.set(DATA_DANCE_UNTIL, now + (long)maxRemaining);
                  kaiser.entityData.set(DATA_DANCE_SOUND_OWNER, ownerId);
               }
            }
         }
      }
   }

   private static boolean isDullStatic(Entity entity) {
      if (entity == null) {
         return false;
      } else if (entity.getTags().contains("dull")) {
         return true;
      } else {
         if (entity instanceof LivingEntity living) {
            try {
               AttributeInstance inst = living.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
               return inst != null && inst.getValue() > 0.0;
            } catch (Throwable var3) {
            }
         }

         return false;
      }
   }

   private static boolean isNonDullLivingEnemy(Entity entity) {
      return entity instanceof LivingEntity && !isDullStatic(entity);
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return this.isDancing() ? null : (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dull_growl_guttural"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      if (!this.isDancing()) {
         this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullstomp")), 0.15F, 1.0F);
      }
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
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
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
      compound.putLong("DanceUntil", this.getDanceUntil());
      compound.putInt("DanceSoundOwner", this.getDanceSoundOwnerId());
      if (this.lastTargetUuid != null) {
         compound.putUUID("LastTargetUuid", this.lastTargetUuid);
      }

      compound.putInt("ProjectileCooldown", this.projectileCooldown);
      compound.putInt("DanceFreezeRemaining", this.danceFreezeRemainingTicks);
      ListTag choirList = new ListTag();

      for (UUID choirId : this.contributingChoirs) {
         CompoundTag entry = new CompoundTag();
         entry.putUUID("Id", choirId);
         choirList.add(entry);
      }

      compound.put("ContributingChoirs", choirList);
      compound.putInt("KaiserChargePoints", this.kaiserChargePoints);
      compound.putInt("KaiserChargeSpendCooldown", this.kaiserChargeSpendCooldown);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("DanceUntil")) {
         this.entityData.set(DATA_DANCE_UNTIL, compound.getLong("DanceUntil"));
      }

      if (compound.contains("DanceSoundOwner")) {
         this.entityData.set(DATA_DANCE_SOUND_OWNER, compound.getInt("DanceSoundOwner"));
      }

      if (compound.hasUUID("LastTargetUuid")) {
         this.lastTargetUuid = compound.getUUID("LastTargetUuid");
      }

      if (compound.contains("ProjectileCooldown")) {
         this.projectileCooldown = compound.getInt("ProjectileCooldown");
      }

      this.danceFreezeRemainingTicks = compound.contains("DanceFreezeRemaining") ? compound.getInt("DanceFreezeRemaining") : -1;
      this.contributingChoirs.clear();
      ListTag choirList = compound.getList("ContributingChoirs", 10);

      for (int i = 0; i < choirList.size(); i++) {
         CompoundTag entry = choirList.getCompound(i);
         if (entry.hasUUID("Id")) {
            this.contributingChoirs.add(entry.getUUID("Id"));
         }
      }

      this.kaiserChargePoints = Math.max(0, compound.getInt("KaiserChargePoints"));
      this.kaiserChargeSpendCooldown = Math.max(0, compound.getInt("KaiserChargeSpendCooldown"));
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
         (EntityType)ThedullingModEntities.KAISER.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.3)
         .add(Attributes.MAX_HEALTH, 60.0)
         .add(Attributes.ARMOR, 0.0)
         .add(Attributes.ATTACK_DAMAGE, 20.0)
         .add(Attributes.FOLLOW_RANGE, 24.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private PlayState movementPredicate(AnimationState<?> event) {
      if (this.animationprocedure.equals("empty")) {
         if (this.isDancing()) {
            return event.setAndContinue(RawAnimation.begin().thenLoop("dancealt1"));
         } else {
            return !event.isMoving() && !(Math.abs(event.getLimbSwingAmount()) > 0.15F)
               ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
               : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
         }
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState<?> event) {
      if (this.isDancing()) {
         this.swinging = false;
         return PlayState.STOP;
      } else {
         if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
            this.swinging = true;
            this.lastSwing = this.level().getGameTime();
         }

         if (this.swinging && this.lastSwing + 30L <= this.level().getGameTime()) {
            this.swinging = false;
         }

         if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
            event.getController().forceAnimationReset();
            return event.setAndContinue(RawAnimation.begin().thenPlay("attack"));
         } else {
            return PlayState.CONTINUE;
         }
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
      this.entityData.set(DATA_DANCE_SOUND_OWNER, -1);
      this.entityData.set(DATA_DANCE_UNTIL, 0L);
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

   private static class KaiserDanceGoal extends Goal {
      private final KaiserEntity kaiser;

      KaiserDanceGoal(KaiserEntity kaiser) {
         this.kaiser = kaiser;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP, Flag.TARGET));
      }

      public boolean canUse() {
         return this.kaiser.isDancing();
      }

      public boolean canContinueToUse() {
         return this.kaiser.isDancing();
      }

      public void start() {
         this.kaiser.getNavigation().stop();
         this.kaiser.setTarget(null);
      }

      public void tick() {
         this.kaiser.getNavigation().stop();
         this.kaiser.setTarget(null);
         this.kaiser.setDeltaMovement(0.0, this.kaiser.getDeltaMovement().y, 0.0);
         this.kaiser.zza = 0.0F;
         this.kaiser.xxa = 0.0F;
      }

      public void stop() {
         this.kaiser.getNavigation().stop();
      }
   }

   @EventBusSubscriber(
      modid = "thedulling",
      bus = Bus.FORGE
   )
   public static class KaiserEvents {
      @SubscribeEvent
      public static void onLivingDeath(LivingDeathEvent event) {
         LivingEntity victim = event.getEntity();
         if (victim.level() instanceof ServerLevel server) {
            if (KaiserEntity.isNonDullLivingEnemy(victim)) {
               Entity killer = event.getSource().getEntity();
               Set<UUID> alreadyTriggered = new HashSet<>();
               if (killer instanceof KaiserEntity killerKaiser && killerKaiser.isAlive()) {
                  killerKaiser.triggerDanceVictory(600, true);
                  alreadyTriggered.add(killerKaiser.getUUID());
               }

               AABB lastTargetScan = victim.getBoundingBox().inflate(32.0);
               List<KaiserEntity> kaisers = server.getEntitiesOfClass(KaiserEntity.class, lastTargetScan, kaiserx -> kaiserx.isAlive() && !kaiserx.isRemoved());
               UUID victimUuid = victim.getUUID();

               for (KaiserEntity kaiser : kaisers) {
                  if (kaiser.lastTargetUuid != null && kaiser.lastTargetUuid.equals(victimUuid) && alreadyTriggered.add(kaiser.getUUID())) {
                     kaiser.triggerDanceVictory(600, true);
                  }
               }

               if (killer instanceof LivingEntity livingKiller && !(livingKiller instanceof KaiserEntity) && KaiserEntity.isDullStatic(livingKiller)) {
                  AABB contributionScan = victim.getBoundingBox().inflate(16.0);

                  for (KaiserEntity kaiserx : server.getEntitiesOfClass(
                     KaiserEntity.class, contributionScan, kaiserxx -> kaiserxx.isAlive() && kaiserxx.isDancing()
                  )) {
                     kaiserx.addDanceContribution(300);
                  }
               }
            }
         }
      }
   }

   private static class KaiserNebulaVolleyGoal extends Goal {
      private final KaiserEntity kaiser;

      KaiserNebulaVolleyGoal(KaiserEntity kaiser) {
         this.kaiser = kaiser;
      }

      public boolean canUse() {
         LivingEntity target = this.kaiser.getTarget();
         return this.isValidNebulaTarget(target) && !this.isTargetTooCloseForNebula(target);
      }

      public boolean canContinueToUse() {
         LivingEntity target = this.kaiser.getTarget();
         return this.isValidNebulaTarget(target) && !this.isTargetTooCloseForNebula(target);
      }

      private boolean isValidNebulaTarget(LivingEntity target) {
         return !this.kaiser.isDancing() && target != null && target.isAlive() && !KaiserEntity.isDullStatic(target);
      }

      private boolean isTargetTooCloseForNebula(LivingEntity target) {
         if (target == null) {
            return true;
         } else {
            double dx = target.getX() - this.kaiser.getX();
            double dz = target.getZ() - this.kaiser.getZ();
            double horizontalDistSqr = dx * dx + dz * dz;
            return horizontalDistSqr < 25.0;
         }
      }

      public void tick() {
         if (this.kaiser.level() instanceof ServerLevel server) {
            LivingEntity var3 = this.kaiser.getTarget();
            if (this.isValidNebulaTarget(var3) && !this.isTargetTooCloseForNebula(var3)) {
               if (this.kaiser.projectileCooldown > 0) {
                  this.kaiser.projectileCooldown--;
               } else {
                  this.kaiser.getLookControl().setLookAt(var3, 30.0F, 30.0F);
                  playNebulaShootSound(server, this.kaiser);
                  if (this.kaiser.random.nextBoolean()) {
                     shootTriple(server, this.kaiser, var3);
                  } else {
                     shootLarge(server, this.kaiser, var3);
                  }

                  this.kaiser.projectileCooldown = 60 + this.kaiser.random.nextInt(21);
               }
            }
         }
      }

      private static void playNebulaShootSound(ServerLevel server, KaiserEntity kaiser) {
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "laserpew"));
         if (sound != null) {
            float pitch = 0.92F + kaiser.random.nextFloat() * 0.16F;
            server.playSound(null, kaiser.getX(), kaiser.getY() + 0.5, kaiser.getZ(), sound, SoundSource.HOSTILE, 1.0F, pitch);
         }
      }

      private static void shootTriple(ServerLevel server, KaiserEntity kaiser, LivingEntity target) {
         Vec3 from = new Vec3(kaiser.getX(), kaiser.getEyeY() - 0.1, kaiser.getZ());
         Vec3 targetPos = target.position().add(0.0, (double)target.getBbHeight() * 0.55, 0.0);
         Vec3 baseDir = targetPos.subtract(from);
         if (!(baseDir.lengthSqr() < 1.0E-6)) {
            baseDir = baseDir.normalize();

            for (double angle : new double[]{-30.0, 0.0, 30.0}) {
               Vec3 dir = rotateY(baseDir, angle);
               Vec3 aimed = from.add(dir.scale(16.0));
               NebulaChargeEntity.shootAt(server, kaiser, from, aimed, 0.85F, 0.5F, 0, 220, 210);
            }
         }
      }

      private static void shootLarge(ServerLevel server, KaiserEntity kaiser, LivingEntity target) {
         Vec3 from = new Vec3(kaiser.getX(), kaiser.getEyeY() - 0.1, kaiser.getZ());
         Vec3 targetPos = target.position().add(0.0, (double)target.getBbHeight() * 0.55, 0.0);
         NebulaChargeEntity.shootAt(server, kaiser, from, targetPos, 0.85F, 2.0F, 0, 220, 210);
      }

      private static Vec3 rotateY(Vec3 vec, double degrees) {
         double radians = Math.toRadians(degrees);
         double cos = Math.cos(radians);
         double sin = Math.sin(radians);
         double x = vec.x * cos + vec.z * sin;
         double z = vec.z * cos - vec.x * sin;
         return new Vec3(x, vec.y, z).normalize();
      }
   }
}
