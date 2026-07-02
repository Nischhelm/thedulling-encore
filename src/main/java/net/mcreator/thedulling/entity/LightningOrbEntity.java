package net.mcreator.thedulling.entity;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

public class LightningOrbEntity extends Entity {
   public static final double RADIUS = 0.75;
   public static final double CORE_RADIUS = 0.375;
   public static final double EXPLOSION_MAX_RADIUS = 4.0;
   private static final double SPEED = 0.85;
   private static final int MAX_LIFETIME_TICKS = 160;
   private static final int EXPLOSION_DURATION_TICKS = 20;
   private static final float EXPLOSION_DAMAGE = 10.0F;
   private static final double SCREEN_SHAKE_RANGE = 16.0;
   private static final int SCREEN_SHAKE_TICKS = 20;
   private static final float SCREEN_SHAKE_INTENSITY = 0.65F;
   private static final String NBT_OWNER = "Owner";
   private static final String NBT_VX = "FixedVX";
   private static final String NBT_VY = "FixedVY";
   private static final String NBT_VZ = "FixedVZ";
   private static final String NBT_EXPLODING = "Exploding";
   private static final String NBT_EXPLOSION_TICKS = "ExplosionTicks";
   private static final String NBT_LIFE_TICKS = "LifeTicks";
   public static final EntityDataAccessor<Float> DATA_VX = SynchedEntityData.defineId(LightningOrbEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Float> DATA_VY = SynchedEntityData.defineId(LightningOrbEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Float> DATA_VZ = SynchedEntityData.defineId(LightningOrbEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Boolean> DATA_EXPLODING = SynchedEntityData.defineId(LightningOrbEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<Integer> DATA_EXPLOSION_TICKS = SynchedEntityData.defineId(LightningOrbEntity.class, EntityDataSerializers.INT);
   private static final TagKey<EntityType<?>> DULL_TYPES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "angelimmune"));
   private static final ResourceKey<DamageType> ELECTRON_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "electron_damage")
   );
   private UUID ownerUuid = null;
   private int lifeTicks = 0;
   private final Set<UUID> damagedByExplosion = new HashSet<>();

   public LightningOrbEntity(EntityType<? extends LightningOrbEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   public LightningOrbEntity(Level level) {
      this((EntityType<? extends LightningOrbEntity>)ThedullingModEntities.LIGHTNING_ORB.get(), level);
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_VX, 0.0F);
      this.entityData.define(DATA_VY, 0.0F);
      this.entityData.define(DATA_VZ, 0.0F);
      this.entityData.define(DATA_EXPLODING, false);
      this.entityData.define(DATA_EXPLOSION_TICKS, 0);
   }

   public static LightningOrbEntity shootFrom(LivingEntity shooter, Vec3 direction) {
      Vec3 start = shooter.getEyePosition().add(direction.normalize().scale(1.0));
      return shoot(shooter.level(), shooter, start, direction);
   }

   public static LightningOrbEntity shoot(Level level, @Nullable Entity owner, Vec3 centerPos, Vec3 direction) {
      if (level != null && !(direction.lengthSqr() < 1.0E-8)) {
         LightningOrbEntity orb = new LightningOrbEntity(level);
         orb.setOwnerEntity(owner);
         orb.setCenterPosition(centerPos);
         orb.setFixedVelocity(direction.normalize().scale(0.85));
         orb.setYRot((float)(Mth.atan2(direction.x, direction.z) * (180.0 / Math.PI)));
         level.addFreshEntity(orb);
         return orb;
      } else {
         return null;
      }
   }

   public void setOwnerEntity(@Nullable Entity owner) {
      this.ownerUuid = owner == null ? null : owner.getUUID();
   }

   @Nullable
   public Entity getOwnerServer() {
      return !this.level().isClientSide && this.ownerUuid != null && this.level() instanceof ServerLevel serverLevel
         ? serverLevel.getEntity(this.ownerUuid)
         : null;
   }

   public void setFixedVelocity(Vec3 velocity) {
      this.entityData.set(DATA_VX, (float)velocity.x);
      this.entityData.set(DATA_VY, (float)velocity.y);
      this.entityData.set(DATA_VZ, (float)velocity.z);
      super.setDeltaMovement(velocity);
   }

   public Vec3 getFixedVelocity() {
      return new Vec3(
         (double)((Float)this.entityData.get(DATA_VX)).floatValue(),
         (double)((Float)this.entityData.get(DATA_VY)).floatValue(),
         (double)((Float)this.entityData.get(DATA_VZ)).floatValue()
      );
   }

   public boolean isExplodingVisual() {
      return (Boolean)this.entityData.get(DATA_EXPLODING);
   }

   public int getExplosionTicks() {
      return (Integer)this.entityData.get(DATA_EXPLOSION_TICKS);
   }

   public boolean isActiveOrb() {
      return this.isAlive() && !this.isRemoved() && !this.isExplodingVisual();
   }

   public Vec3 getCenterPosition() {
      return this.position().add(0.0, 0.75, 0.0);
   }

   public void setCenterPosition(Vec3 center) {
      this.moveTo(center.x, center.y - 0.75, center.z, this.getYRot(), this.getXRot());
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void tick() {
      super.tick();
      this.setNoGravity(true);
      this.noPhysics = true;
      if (this.isExplodingVisual()) {
         this.tickExplosion();
      } else {
         Vec3 motion = this.getFixedVelocity();
         if (!this.level().isClientSide) {
            this.lifeTicks++;
            if (this.lifeTicks >= 160) {
               this.beginExplosion(this.getCenterPosition());
               return;
            }

            Vec3 start = this.getCenterPosition();
            Vec3 end = start.add(motion);
            BlockHitResult blockHit = this.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, this));
            boolean hitBlock = blockHit.getType() != Type.MISS;
            Vec3 entityEnd = hitBlock ? blockHit.getLocation() : end;
            Vec3 entityHitPos = this.findEntityImpactPoint(start, entityEnd);
            if (entityHitPos != null) {
               this.beginExplosion(entityHitPos);
               return;
            }

            if (hitBlock) {
               this.beginExplosion(blockHit.getLocation());
               return;
            }
         }

         this.move(MoverType.SELF, motion);
         super.setDeltaMovement(motion);
      }
   }

   private void tickExplosion() {
      if (!this.level().isClientSide) {
         int age = (Integer)this.entityData.get(DATA_EXPLOSION_TICKS) + 1;
         this.entityData.set(DATA_EXPLOSION_TICKS, age);
         this.damageExplosionShell(age);
         if (age >= 20) {
            this.discard();
         }
      }
   }

   @Nullable
   private Vec3 findEntityImpactPoint(Vec3 start, Vec3 end) {
      Vec3 delta = end.subtract(start);
      AABB sweep = this.getBoundingBox().expandTowards(delta).inflate(0.75);
      List<Entity> candidates = this.level().getEntities(this, sweep, this::canImpactEntity);
      double bestDist = Double.MAX_VALUE;
      Vec3 bestHit = null;

      for (Entity entity : candidates) {
         AABB box = entity.getBoundingBox().inflate(0.3375);
         Optional<Vec3> hit = box.clip(start, end);
         if (!hit.isEmpty()) {
            double dist = start.distanceToSqr(hit.get());
            if (dist < bestDist) {
               bestDist = dist;
               bestHit = hit.get();
            }
         }
      }

      return bestHit;
   }

   private boolean canImpactEntity(Entity entity) {
      if (entity instanceof LivingEntity living) {
         if (!living.isAlive()) {
            return false;
         } else {
            return this.ownerUuid != null && this.ownerUuid.equals(entity.getUUID()) ? false : !entity.getType().is(DULL_TYPES);
         }
      } else {
         return false;
      }
   }

   private void beginExplosion(Vec3 center) {
      if (!this.isExplodingVisual()) {
         this.setCenterPosition(center);
         this.setFixedVelocity(Vec3.ZERO);
         this.entityData.set(DATA_EXPLODING, true);
         this.entityData.set(DATA_EXPLOSION_TICKS, 0);
         this.damagedByExplosion.clear();
         if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            this.playExplosionSound(serverLevel, center);
            this.sendScreenShakeNearby(serverLevel, center);
         }
      }
   }

   private void damageExplosionShell(int age) {
      if (this.level() instanceof ServerLevel serverLevel) {
         Vec3 var12 = this.getCenterPosition();
         double radius = getExplosionRadius(age);
         AABB box = new AABB(var12, var12).inflate(5.0);

         for (LivingEntity target : serverLevel.getEntitiesOfClass(
            LivingEntity.class, box, entity -> entity.isAlive() && !this.damagedByExplosion.contains(entity.getUUID()) && this.canExplosionDamage(entity)
         )) {
            double dist = distanceToAabb(var12, target.getBoundingBox());
            if (dist <= radius) {
               target.hurt(this.electronDamage(serverLevel), 10.0F);
               this.damagedByExplosion.add(target.getUUID());
            }
         }
      }
   }

   private boolean canExplosionDamage(LivingEntity entity) {
      return this.ownerUuid != null && this.ownerUuid.equals(entity.getUUID()) ? false : !entity.getType().is(DULL_TYPES);
   }

   public static double getExplosionRadius(int age) {
      double progress = Mth.clamp((double)age / 20.0, 0.0, 1.0);
      double eased = 1.0 - Math.pow(1.0 - progress, 3.0);
      return 4.0 * eased;
   }

   private static double distanceToAabb(Vec3 point, AABB box) {
      double x = Mth.clamp(point.x, box.minX, box.maxX);
      double y = Mth.clamp(point.y, box.minY, box.maxY);
      double z = Mth.clamp(point.z, box.minZ, box.maxZ);
      return point.distanceTo(new Vec3(x, y, z));
   }

   private DamageSource electronDamage(ServerLevel level) {
      Entity owner = this.getOwnerServer();
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ELECTRON_DAMAGE), this, owner);
   }

   private void playExplosionSound(ServerLevel level, Vec3 pos) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "electricity"));
      if (sound != null) {
         float pitch = 0.85F + level.getRandom().nextFloat() * 0.3F;
         level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.HOSTILE, 2.0F, pitch);
      }
   }

   private void sendScreenShakeNearby(ServerLevel level, Vec3 pos) {
      if (DullingNetwork.CHANNEL != null) {
         double rangeSqr = 256.0;

         for (ServerPlayer player : level.players()) {
            if (!(player.distanceToSqr(pos.x, pos.y, pos.z) > rangeSqr)) {
               DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(20, 0.65F));
            }
         }
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      if (this.ownerUuid != null) {
         tag.putUUID("Owner", this.ownerUuid);
      }

      Vec3 velocity = this.getFixedVelocity();
      tag.putDouble("FixedVX", velocity.x);
      tag.putDouble("FixedVY", velocity.y);
      tag.putDouble("FixedVZ", velocity.z);
      tag.putBoolean("Exploding", this.isExplodingVisual());
      tag.putInt("ExplosionTicks", this.getExplosionTicks());
      tag.putInt("LifeTicks", this.lifeTicks);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.hasUUID("Owner")) {
         this.ownerUuid = tag.getUUID("Owner");
      } else {
         this.ownerUuid = null;
      }

      this.setFixedVelocity(new Vec3(tag.getDouble("FixedVX"), tag.getDouble("FixedVY"), tag.getDouble("FixedVZ")));
      this.entityData.set(DATA_EXPLODING, tag.getBoolean("Exploding"));
      this.entityData.set(DATA_EXPLOSION_TICKS, tag.getInt("ExplosionTicks"));
      this.lifeTicks = tag.getInt("LifeTicks");
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public void push(Entity entity) {
   }

   public void push(double x, double y, double z) {
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }
}
