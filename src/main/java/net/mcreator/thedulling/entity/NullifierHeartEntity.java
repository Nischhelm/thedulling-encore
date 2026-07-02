package net.mcreator.thedulling.entity;

import java.util.Optional;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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

public class NullifierHeartEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(NullifierHeartEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(NullifierHeartEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(NullifierHeartEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Optional<UUID>> LINKED_NULLIFIER_UUID = SynchedEntityData.defineId(
      NullifierHeartEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   public static final EntityDataAccessor<Optional<UUID>> TOTEM_OWNER_UUID = SynchedEntityData.defineId(
      NullifierHeartEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   public static final EntityDataAccessor<Boolean> TOTEM_HEART = SynchedEntityData.defineId(NullifierHeartEntity.class, EntityDataSerializers.BOOLEAN);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private boolean releasedByNullifierExit = false;
   private boolean alreadyKilledLinkedNullifier = false;
   String prevAnim = "empty";

   public NullifierHeartEntity(SpawnEntity packet, Level world) {
      this((EntityType<NullifierHeartEntity>)ThedullingModEntities.NULLIFIER_HEART.get(), world);
   }

   public NullifierHeartEntity(EntityType<NullifierHeartEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "black");
      this.entityData.define(LINKED_NULLIFIER_UUID, Optional.empty());
      this.entityData.define(TOTEM_OWNER_UUID, Optional.empty());
      this.entityData.define(TOTEM_HEART, false);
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
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.sculk.break"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.sculk_sensor.break"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (this.isTotemHeart()) {
         return false;
      } else if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.CACTUS)) {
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

   public boolean isInvulnerableTo(DamageSource source) {
      return this.isTotemHeart() ? true : super.isInvulnerableTo(source);
   }

   public boolean isTotemHeart() {
      return (Boolean)this.entityData.get(TOTEM_HEART);
   }

   public Optional<UUID> getTotemOwnerUUID() {
      return (Optional<UUID>)this.entityData.get(TOTEM_OWNER_UUID);
   }

   public void configureAsTotemHeart(ServerPlayer owner) {
      this.entityData.set(TOTEM_HEART, true);
      this.entityData.set(TOTEM_OWNER_UUID, Optional.of(owner.getUUID()));
      this.entityData.set(LINKED_NULLIFIER_UUID, Optional.empty());
      this.setInvulnerable(true);
      this.setNoAi(true);
      this.setPersistenceRequired();
      this.setTexture("black");
   }

   public void discardFromTotemUse() {
      this.discard();
   }

   private void validateTotemHeartServer() {
      if (this.level() instanceof ServerLevel serverLevel) {
         Optional<UUID> ownerId = this.getTotemOwnerUUID();
         if (!ownerId.isPresent()) {
            this.discard();
         } else {
            if (!(serverLevel.getEntity(ownerId.get()) instanceof ServerPlayer player) || !player.isAlive()) {
               this.discard();
               return;
            }

            if (this.distanceToSqr(player) > 4096.0) {
               this.discard();
            } else {
               if (!playerHasNullifierTotem(player)) {
                  this.discard();
               }
            }
         }
      }
   }

   private static boolean playerHasNullifierTotem(ServerPlayer player) {
      Item totem = (Item)ThedullingModItems.NULLIFIER_TOTEM.get();

      for (ItemStack stack : player.getInventory().items) {
         if (!stack.isEmpty() && stack.getItem() == totem) {
            return true;
         }
      }

      for (ItemStack stackx : player.getInventory().offhand) {
         if (!stackx.isEmpty() && stackx.getItem() == totem) {
            return true;
         }
      }

      return false;
   }

   public Optional<UUID> getLinkedNullifierUUID() {
      return (Optional<UUID>)this.entityData.get(LINKED_NULLIFIER_UUID);
   }

   public void setLinkedNullifierUUID(UUID uuid) {
      this.entityData.set(LINKED_NULLIFIER_UUID, uuid == null ? Optional.empty() : Optional.of(uuid));
   }

   public void discardFromNullifierExit() {
      this.releasedByNullifierExit = true;
      this.discard();
   }

   private NullifierEntity getLinkedNullifier(ServerLevel serverLevel) {
      Optional<UUID> uuid = this.getLinkedNullifierUUID();
      if (!uuid.isPresent()) {
         return null;
      } else {
         return serverLevel.getEntity(uuid.get()) instanceof NullifierEntity nullifier ? nullifier : null;
      }
   }

   private void killLinkedNullifier() {
      if (!this.releasedByNullifierExit && !this.alreadyKilledLinkedNullifier) {
         if (this.level() instanceof ServerLevel serverLevel) {
            NullifierEntity nullifier = this.getLinkedNullifier(serverLevel);
            if (nullifier != null && nullifier.isAlive()) {
               this.alreadyKilledLinkedNullifier = true;
               nullifier.dieBecauseHeartWasDestroyed();
            }
         }
      }
   }

   private void validateLinkServer() {
      if (!this.releasedByNullifierExit) {
         if (this.level() instanceof ServerLevel serverLevel) {
            NullifierEntity nullifier = this.getLinkedNullifier(serverLevel);
            if (nullifier != null && nullifier.isAlive() && nullifier.isShadowForm()) {
               if (!nullifier.getLinkedHeartUUID().isPresent() || !nullifier.getLinkedHeartUUID().get().equals(this.getUUID())) {
                  this.discard();
               }
            } else {
               this.discard();
            }
         }
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("TotemHeart", this.isTotemHeart());
      this.getLinkedNullifierUUID().ifPresent(uuid -> compound.putUUID("LinkedNullifierUUID", uuid));
      this.getTotemOwnerUUID().ifPresent(uuid -> compound.putUUID("TotemOwnerUUID", uuid));
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.hasUUID("LinkedNullifierUUID")) {
         this.entityData.set(LINKED_NULLIFIER_UUID, Optional.of(compound.getUUID("LinkedNullifierUUID")));
      } else {
         this.entityData.set(LINKED_NULLIFIER_UUID, Optional.empty());
      }

      this.entityData.set(TOTEM_HEART, compound.getBoolean("TotemHeart"));
      if (compound.hasUUID("TotemOwnerUUID")) {
         this.entityData.set(TOTEM_OWNER_UUID, Optional.of(compound.getUUID("TotemOwnerUUID")));
      } else {
         this.entityData.set(TOTEM_OWNER_UUID, Optional.empty());
      }

      this.setInvulnerable(this.isTotemHeart());
      this.setNoAi(this.isTotemHeart());
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide && this.isAlive() && this.tickCount % 20 == 0) {
         if (this.isTotemHeart()) {
            this.validateTotemHeartServer();
         } else {
            this.validateLinkServer();
         }
      }
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 0.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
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
      if (this.isTotemHeart()) {
         this.discard();
      } else {
         this.deathTime++;
         if (this.deathTime == 1) {
            this.killLinkedNullifier();
         }

         if (this.deathTime == 20) {
            this.remove(RemovalReason.KILLED);
            this.dropExperience();
         }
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
