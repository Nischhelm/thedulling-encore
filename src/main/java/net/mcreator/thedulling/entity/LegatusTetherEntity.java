package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModEntities;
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
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class LegatusTetherEntity extends Entity {
   public static final int KIND_NONE = 0;
   public static final int KIND_ALLY = 1;
   public static final int KIND_VEILED = 2;
   public static final int KIND_ENEMY = 3;
   public static final int STATE_FLYING = 0;
   public static final int STATE_TETHERED = 1;
   public static final int STATE_RETRACTING = 2;
   private static final double SPEED = 0.85;
   private static final double RETRACT_SPEED = 1.5;
   private static final double MAX_RANGE = 24.0;
   private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(LegatusTetherEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> TARGET_ID = SynchedEntityData.defineId(LegatusTetherEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> LINK_KIND = SynchedEntityData.defineId(LegatusTetherEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(LegatusTetherEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> SUPPORT_SHOT = SynchedEntityData.defineId(LegatusTetherEntity.class, EntityDataSerializers.BOOLEAN);
   private Vec3 launchPos = Vec3.ZERO;
   private int linkTicksRemaining = 0;
   private boolean supportResistanceApplied = false;
   private boolean cleanedUp = false;

   public LegatusTetherEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends LegatusTetherEntity>)ThedullingModEntities.LEGATUS_TETHER.get(), world);
   }

   public LegatusTetherEntity(EntityType<? extends LegatusTetherEntity> type, Level world) {
      super(type, world);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   public static LegatusTetherEntity create(LegatusEntity owner, LivingEntity target, boolean supportShot) {
      if (owner != null && target != null) {
         LegatusTetherEntity tether = new LegatusTetherEntity(
            (EntityType<? extends LegatusTetherEntity>)ThedullingModEntities.LEGATUS_TETHER.get(), owner.level()
         );
         Vec3 origin = getOrigin(owner);
         tether.moveTo(origin.x, origin.y, origin.z, owner.getYRot(), owner.getXRot());
         tether.launchPos = origin;
         tether.setOwnerId(owner.getId());
         tether.setTargetId(target.getId());
         tether.setSupportShot(supportShot);
         Vec3 aim = getAnchor(target).subtract(origin);
         if (aim.lengthSqr() < 1.0E-6) {
            aim = owner.getLookAngle();
         }

         tether.setDeltaMovement(aim.normalize().scale(0.85));
         return tether;
      } else {
         return null;
      }
   }

   protected void defineSynchedData() {
      this.entityData.define(OWNER_ID, -1);
      this.entityData.define(TARGET_ID, -1);
      this.entityData.define(LINK_KIND, 0);
      this.entityData.define(STATE, 0);
      this.entityData.define(SUPPORT_SHOT, false);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void readAdditionalSaveData(CompoundTag compound) {
   }

   protected void addAdditionalSaveData(CompoundTag compound) {
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public EntityDimensions getDimensions(Pose pose) {
      return EntityDimensions.fixed(0.25F, 0.25F);
   }

   public boolean isAttackable() {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         this.clientVisualTick();
      } else {
         LegatusEntity owner = this.getOwnerLegatus();
         if (owner != null && owner.isAlive()) {
            switch (this.getStateId()) {
               case 0:
                  this.tickFlying(owner);
                  break;
               case 1:
                  this.tickLatched(owner);
                  break;
               case 2:
                  this.tickRetracting(owner);
            }
         } else {
            this.cleanupLinkEffects();
            this.discard();
         }
      }
   }

   private void clientVisualTick() {
      if (this.getStateId() == 1) {
         LivingEntity target = this.getLinkedTarget();
         if (target != null && target.isAlive()) {
            Vec3 a = getAnchor(target);
            this.setPos(a.x, a.y, a.z);
         }
      }
   }

   private void tickFlying(LegatusEntity owner) {
      LivingEntity intendedTarget = this.getLinkedTarget();
      if (intendedTarget != null && intendedTarget.isAlive()) {
         Vec3 current = this.position();
         Vec3 next = current.add(this.getDeltaMovement());
         BlockHitResult blockHit = this.level().clip(new ClipContext(current, next, Block.COLLIDER, Fluid.NONE, this));
         if (blockHit.getType() != Type.MISS) {
            this.setPos(blockHit.getLocation().x, blockHit.getLocation().y, blockHit.getLocation().z);
            this.beginRetraction();
         } else {
            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
               this.level(), this, current, next, this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(0.35), e -> {
                  if (e instanceof LivingEntity livingx && livingx.isAlive() && e.getId() == this.getTargetId()) {
                     return true;
                  }

                  return false;
               }
            );
            if (entityHit != null && entityHit.getEntity() instanceof LivingEntity living) {
               this.startLink(owner, living);
            } else {
               this.setPos(next.x, next.y, next.z);
               if (this.position().distanceToSqr(this.launchPos) > 576.0 || owner.distanceToSqr(this) > 576.0) {
                  this.beginRetraction();
               }
            }
         }
      } else {
         this.beginRetraction();
      }
   }

   private void startLink(LegatusEntity owner, LivingEntity target) {
      if (target != null && target.isAlive()) {
         int kind;
         if (this.isSupportShot()) {
            if (isVeiledMob(target)) {
               kind = 2;
            } else {
               if (!isDullAlly(target)) {
                  this.beginRetraction();
                  return;
               }

               kind = 1;
            }
         } else {
            kind = 3;
         }

         this.setLinkKind(kind);
         this.setStateId(1);
         this.setDeltaMovement(Vec3.ZERO);
         Vec3 anchor = getAnchor(target);
         this.setPos(anchor.x, anchor.y, anchor.z);
         if (kind == 1) {
            this.linkTicksRemaining = Integer.MAX_VALUE;
            this.applySupportLinkStart(target);
            this.refreshSupportEffects(target, owner);
         } else if (kind == 2) {
            this.linkTicksRemaining = Integer.MAX_VALUE;
         } else {
            this.linkTicksRemaining = 100;
            if (target instanceof Player player) {
               player.displayClientMessage(Component.literal("You've been grabbed by a Legatus.").withStyle(style -> style.withColor(12118204)), false);
            }
         }
      } else {
         this.beginRetraction();
      }
   }

   private void tickLatched(LegatusEntity owner) {
      LivingEntity target = this.getLinkedTarget();
      if (target != null && target.isAlive()) {
         if (!(owner.distanceToSqr(target) > 576.0) && !this.isBlocked(owner, target)) {
            Vec3 anchor = getAnchor(target);
            this.setPos(anchor.x, anchor.y, anchor.z);
            int kind = this.getLinkKind();
            if (kind == 1) {
               if (this.tickCount % 10 == 0) {
                  this.refreshSupportEffects(target, owner);
               }
            } else if (kind == 2) {
               if (!isVeiledMob(target)) {
                  this.cleanupLinkEffects();
                  this.beginRetraction();
               } else {
                  if (this.level() instanceof ServerLevel sLevel) {
                     sLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY(0.5), target.getZ(), 4, 0.25, 0.35, 0.25, 0.01);
                  }

                  if (this.tickCount % 5 == 0) {
                     float siphon = 2.0F;
                     if (target.hurt(owner.damageSources().magic(), siphon)) {
                        owner.heal(siphon);
                     }
                  }

                  if (!target.isAlive() || target.getHealth() <= 0.0F) {
                     this.cleanupLinkEffects();
                     this.beginRetraction();
                  }
               }
            } else {
               if (kind == 3) {
                  this.restrictEnemyMovement(target);
                  if (target instanceof Player player && this.canPlayerSnap(player, owner)) {
                     this.cleanupLinkEffects();
                     this.beginRetraction();
                     owner.notifyPlayerSnappedTether();
                     return;
                  }

                  this.linkTicksRemaining--;
                  if (this.linkTicksRemaining <= 0) {
                     this.cleanupLinkEffects();
                     this.beginRetraction();
                  }
               }
            }
         } else {
            this.cleanupLinkEffects();
            this.beginRetraction();
         }
      } else {
         this.cleanupLinkEffects();
         this.beginRetraction();
      }
   }

   private void tickRetracting(LegatusEntity owner) {
      Vec3 end = getOrigin(owner);
      Vec3 current = this.position();
      Vec3 delta = end.subtract(current);
      double dist = delta.length();
      if (!(dist <= 1.5) && !(dist <= 0.5)) {
         double step = Math.min(1.5, dist);
         Vec3 move = delta.scale(step / dist);
         this.setDeltaMovement(move);
         this.setPos(current.x + move.x, current.y + move.y, current.z + move.z);
      } else {
         this.setPos(end.x, end.y, end.z);
         this.setDeltaMovement(Vec3.ZERO);
         this.discard();
      }
   }

   private void beginRetraction() {
      this.setStateId(2);
      this.setTargetId(-1);
      this.setLinkKind(0);
      this.setDeltaMovement(Vec3.ZERO);
   }

   private void cleanupLinkEffects() {
      if (!this.cleanedUp) {
         this.cleanedUp = true;
         LivingEntity target = this.getLinkedTarget();
         if (target != null) {
            if (this.supportResistanceApplied) {
               releaseTrackedEffect(target, "LegatusResLinks", MobEffects.DAMAGE_RESISTANCE);
               this.supportResistanceApplied = false;
            }
         }
      }
   }

   private void applySupportLinkStart(LivingEntity target) {
      incrementTrackedEffect(target, "LegatusResLinks");
      this.supportResistanceApplied = true;
   }

   private void refreshSupportEffects(LivingEntity target, Entity source) {
      target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 220, 2, false, false, true), source);
   }

   private void restrictEnemyMovement(LivingEntity target) {
      Vec3 v = target.getDeltaMovement();
      if (target instanceof Player) {
         target.setDeltaMovement(v.x * 0.35, v.y > 0.0 ? v.y * 0.6 : v.y, v.z * 0.35);
      } else {
         target.setDeltaMovement(v.x * 0.15, v.y > 0.0 ? v.y * 0.35 : v.y, v.z * 0.15);
         if (target instanceof Mob mob) {
            mob.getNavigation().stop();
         }
      }

      target.hurtMarked = true;
   }

   private boolean canPlayerSnap(Player player, LegatusEntity owner) {
      if (!this.hasSwordEquipped(player)) {
         return false;
      } else if (!player.swinging && player.swingTime <= 0) {
         return false;
      } else if (!player.hasLineOfSight(owner)) {
         return false;
      } else {
         Vec3 look = player.getLookAngle().normalize();
         Vec3 toLegatus = owner.getEyePosition().subtract(player.getEyePosition()).normalize();
         return look.dot(toLegatus) > 0.92;
      }
   }

   private boolean hasSwordEquipped(Player player) {
      return player.getMainHandItem().getItem() instanceof SwordItem || player.getOffhandItem().getItem() instanceof SwordItem;
   }

   private boolean isBlocked(LegatusEntity owner, LivingEntity target) {
      Vec3 start = getOrigin(owner);
      Vec3 end = getAnchor(target);
      BlockHitResult hit = this.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, owner));
      return hit.getType() != Type.MISS;
   }

   private static boolean isVeiledMob(LivingEntity entity) {
      if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
         return true;
      }

      return false;
   }

   private static boolean isDullAlly(LivingEntity entity) {
      return entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull")));
   }

   private static Vec3 getOrigin(LegatusEntity owner) {
      return owner.position().add(0.0, (double)owner.getBbHeight() * 0.72, 0.0);
   }

   private static Vec3 getAnchor(LivingEntity target) {
      return target.position().add(0.0, (double)target.getBbHeight() * 0.55, 0.0);
   }

   private static void incrementTrackedEffect(LivingEntity target, String key) {
      CompoundTag pd = target.getPersistentData();
      pd.putInt(key, pd.getInt(key) + 1);
   }

   private static void releaseTrackedEffect(LivingEntity target, String key, MobEffect effect) {
      CompoundTag pd = target.getPersistentData();
      int current = pd.getInt(key);
      if (current <= 1) {
         pd.remove(key);
         target.removeEffect(effect);
      } else {
         pd.putInt(key, current - 1);
      }
   }

   public Vec3 getRenderStartPos(float partialTick) {
      LegatusEntity owner = this.getOwnerLegatus();
      if (owner == null) {
         return this.getPosition(partialTick);
      } else {
         Vec3 ownerPos = owner.getPosition(partialTick);
         return ownerPos.add(0.0, (double)owner.getBbHeight() * 0.72, 0.0);
      }
   }

   public boolean isOwnedBy(LegatusEntity owner) {
      return owner != null && owner.getId() == this.getOwnerId();
   }

   public boolean referencesTarget(LivingEntity target) {
      return target != null && target.getId() == this.getTargetId();
   }

   public LegatusEntity getOwnerLegatus() {
      return this.level().getEntity(this.getOwnerId()) instanceof LegatusEntity legatus ? legatus : null;
   }

   public LivingEntity getLinkedTarget() {
      return this.level().getEntity(this.getTargetId()) instanceof LivingEntity living ? living : null;
   }

   public int getOwnerId() {
      return (Integer)this.entityData.get(OWNER_ID);
   }

   public void setOwnerId(int id) {
      this.entityData.set(OWNER_ID, id);
   }

   public int getTargetId() {
      return (Integer)this.entityData.get(TARGET_ID);
   }

   public void setTargetId(int id) {
      this.entityData.set(TARGET_ID, id);
   }

   public int getLinkKind() {
      return (Integer)this.entityData.get(LINK_KIND);
   }

   public void setLinkKind(int kind) {
      this.entityData.set(LINK_KIND, kind);
   }

   public int getStateId() {
      return (Integer)this.entityData.get(STATE);
   }

   public void setStateId(int state) {
      this.entityData.set(STATE, state);
   }

   public boolean isSupportShot() {
      return (Boolean)this.entityData.get(SUPPORT_SHOT);
   }

   public void setSupportShot(boolean value) {
      this.entityData.set(SUPPORT_SHOT, value);
   }

   public boolean isLatched() {
      return this.getStateId() == 1;
   }

   public boolean isRetracting() {
      return this.getStateId() == 2;
   }
}
