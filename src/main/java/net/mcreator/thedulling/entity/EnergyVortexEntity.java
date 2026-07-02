package net.mcreator.thedulling.entity;

import java.util.UUID;
import javax.annotation.Nullable;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

public class EnergyVortexEntity extends Entity {
   private static final EntityDataAccessor<Integer> TOTAL_LIFE_TICKS = SynchedEntityData.defineId(EnergyVortexEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> MAX_HEIGHT = SynchedEntityData.defineId(EnergyVortexEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> MAX_RADIUS = SynchedEntityData.defineId(EnergyVortexEntity.class, EntityDataSerializers.FLOAT);
   public static final int TRANSITION_TICKS = 80;
   private int lightningCooldown;
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   @Nullable
   private UUID ownerUUID;
   private double driftAngle;
   private double driftSpeed;
   private int driftChangeCooldown;

   public EnergyVortexEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends EnergyVortexEntity>)ThedullingModEntities.ENERGY_VORTEX.get(), level);
   }

   public EnergyVortexEntity(EntityType<? extends EnergyVortexEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.blocksBuilding = false;
      this.driftAngle = this.random.nextDouble() * Math.PI * 2.0;
      this.driftSpeed = 0.03;
      this.driftChangeCooldown = 0;
      this.lightningCooldown = 3 + this.random.nextInt(4);
   }

   protected void defineSynchedData() {
      this.entityData.define(TOTAL_LIFE_TICKS, 200);
      this.entityData.define(MAX_HEIGHT, 28.0F);
      this.entityData.define(MAX_RADIUS, 5.5F);
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public void setup(int totalLifeTicks, float maxHeight, float maxRadius, @Nullable UUID ownerUUID) {
      this.entityData.set(TOTAL_LIFE_TICKS, Math.max(161, totalLifeTicks));
      this.entityData.set(MAX_HEIGHT, Math.max(4.0F, maxHeight));
      this.entityData.set(MAX_RADIUS, Math.max(1.0F, maxRadius));
      this.ownerUUID = ownerUUID;
   }

   public int getTotalLifeTicks() {
      return (Integer)this.entityData.get(TOTAL_LIFE_TICKS);
   }

   public float getMaxHeight() {
      return (Float)this.entityData.get(MAX_HEIGHT);
   }

   public float getMaxRadius() {
      return (Float)this.entityData.get(MAX_RADIUS);
   }

   public float getVisualScale(float partialTick) {
      float age = (float)this.tickCount + partialTick;
      float total = (float)this.getTotalLifeTicks();
      float fadeIn = Mth.clamp(age / 80.0F, 0.0F, 1.0F);
      float fadeOut = Mth.clamp((total - age) / 80.0F, 0.0F, 1.0F);
      return fadeIn * fadeOut;
   }

   public float getCurrentHeight(float partialTick) {
      return this.getMaxHeight() * this.getVisualScale(partialTick);
   }

   public float getCurrentRadius(float partialTick) {
      return this.getMaxRadius() * this.getVisualScale(partialTick);
   }

   public boolean isNoGravity() {
      return true;
   }

   @Nullable
   public LivingEntity getOwnerLiving() {
      if (this.ownerUUID != null && this.level() instanceof ServerLevel slevel) {
         return slevel.getEntity(this.ownerUUID) instanceof LivingEntity le ? le : null;
      } else {
         return null;
      }
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         ServerLevel slevel = (ServerLevel)this.level();
         if (this.tickCount >= this.getTotalLifeTicks()) {
            this.discard();
         } else {
            this.updateGroundDrift(slevel);
            this.emitTipEffects(slevel);
            this.tickInternalLightning(slevel);
            this.applyVortexForcesAndDamage(slevel);
            this.scourGround(slevel);
            this.applySpawnScreenshake(slevel);
         }
      }
   }

   private void tickInternalLightning(ServerLevel level) {
      if (--this.lightningCooldown <= 0) {
         this.lightningCooldown = 3 + this.random.nextInt(4);
         float radius = this.getCurrentRadius(0.0F);
         float height = this.getCurrentHeight(0.0F);
         if (!(radius <= 0.2F) && !(height <= 0.5F)) {
            double ang = this.random.nextDouble() * (Math.PI * 2);
            double dist = Math.sqrt(this.random.nextDouble()) * (double)radius;
            double x = this.getX() + Math.cos(ang) * dist;
            double z = this.getZ() + Math.sin(ang) * dist;
            double y = this.getY() + this.random.nextDouble() * (double)height;
            LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
               bolt.moveTo(x, y, z);
               level.addFreshEntity(bolt);
            }

            this.fireDarkEnergyProjectile(level, x, y, z);
         }
      }
   }

   private void fireDarkEnergyProjectile(ServerLevel level, double sx, double sy, double sz) {
      Entity raw = null;

      try {
         raw = ((EntityType)ThedullingModEntities.DARK_ENERGY_PROJECTILE.get()).create(level);
      } catch (Throwable var20) {
      }

      if (raw instanceof Projectile projectile) {
         projectile.setPos(sx, sy, sz);
         LivingEntity owner = this.getOwnerLiving();
         if (owner != null) {
            projectile.setOwner(owner);
         }

         LivingEntity target = this.findNearbyDarkEnergyTarget(level, sx, sy, sz);
         double dx;
         double dy;
         double dz;
         if (target != null) {
            dx = target.getX() - sx;
            dy = target.getEyeY() - sy;
            dz = target.getZ() - sz;
         } else {
            double ang = this.random.nextDouble() * (Math.PI * 2);
            dx = Math.cos(ang);
            dz = Math.sin(ang);
            dy = -(0.15 + this.random.nextDouble() * 0.45);
         }

         projectile.shoot(dx, dy, dz, 0.9F, 0.0F);
         level.addFreshEntity(projectile);
      }
   }

   @Nullable
   private LivingEntity findNearbyDarkEnergyTarget(ServerLevel level, double sx, double sy, double sz) {
      double range = Math.max(20.0, (double)this.getCurrentRadius(0.0F) * 4.0);
      AABB box = new AABB(sx - range, sy - range, sz - range, sx + range, sy + range, sz + range);
      LivingEntity best = null;
      double bestDistSqr = Double.MAX_VALUE;

      for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, box, this::canDarkEnergyTarget)) {
         double d = candidate.distanceToSqr(sx, sy, sz);
         if (d < bestDistSqr) {
            bestDistSqr = d;
            best = candidate;
         }
      }

      return best;
   }

   private boolean canDarkEnergyTarget(LivingEntity entity) {
      if (entity != null && entity.isAlive() && !entity.isRemoved()) {
         if (this.ownerUUID != null && this.ownerUUID.equals(entity.getUUID())) {
            return false;
         } else if (entity.getType().is(DULL_TAG)) {
            return false;
         } else {
            if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
               return false;
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private void updateGroundDrift(ServerLevel level) {
      if (--this.driftChangeCooldown <= 0) {
         this.driftChangeCooldown = 25 + this.random.nextInt(40);
         this.driftAngle = this.driftAngle + (this.random.nextDouble() - 0.5) * 1.2;
         this.driftSpeed = 0.02 + this.random.nextDouble() * 0.04;
      }

      double motionX = Math.cos(this.driftAngle) * this.driftSpeed;
      double motionZ = Math.sin(this.driftAngle) * this.driftSpeed;
      double newX = this.getX() + motionX;
      double newY = this.getY();
      double newZ = this.getZ() + motionZ;
      this.setDeltaMovement(motionX, 0.0, motionZ);
      this.setPos(newX, newY, newZ);
   }

   private double findGroundY(ServerLevel level, double x, double z) {
      BlockPos top = level.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0.0, z));
      return (double)top.getY();
   }

   private void emitTipEffects(ServerLevel level) {
      double tipY = this.findGroundY(level, this.getX(), this.getZ());
      if ((this.tickCount & 1) == 0) {
         double spread = Math.max(0.4, (double)this.getCurrentRadius(0.0F) * 0.35);
         level.sendParticles(
            ParticleTypes.EXPLOSION,
            this.getX() + (this.random.nextDouble() - 0.5) * spread,
            tipY + 0.15,
            this.getZ() + (this.random.nextDouble() - 0.5) * spread,
            1,
            0.0,
            0.0,
            0.0,
            0.0
         );
      }

      if (this.tickCount % 8 == 0) {
         level.playSound(
            null,
            this.getX(),
            tipY,
            this.getZ(),
            (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.generic.explode")),
            SoundSource.HOSTILE,
            0.8F,
            0.85F + this.random.nextFloat() * 0.2F
         );
      }
   }

   private void applyVortexForcesAndDamage(ServerLevel level) {
      float radius = this.getCurrentRadius(0.0F);
      float height = this.getCurrentHeight(0.0F);
      if (!(radius <= 0.05F) && !(height <= 0.25F)) {
         double pullRadius = Math.max((double)radius * 2.25, (double)radius + 5.0);
         AABB box = new AABB(
            this.getX() - pullRadius, this.getY(), this.getZ() - pullRadius, this.getX() + pullRadius, this.getY() + (double)height, this.getZ() + pullRadius
         );

         for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, this::canAffect)) {
            Vec3 rel = target.position().subtract(this.position());
            double dx = rel.x;
            double dz = rel.z;
            double horizontalDist = Math.sqrt(dx * dx + dz * dz);
            double relativeY = target.getY() - this.getY();
            if (horizontalDist < 0.001) {
               horizontalDist = 0.001;
            }

            Vec3 radialIn = new Vec3(-dx / horizontalDist, 0.0, -dz / horizontalDist);
            Vec3 tangent = new Vec3(-dz / horizontalDist, 0.0, dx / horizontalDist);
            double distFactor = 1.0 - Mth.clamp(horizontalDist / pullRadius, 0.0, 1.0);
            double heightFactor = 1.0 - Mth.clamp(relativeY / Math.max(1.0, (double)height), 0.0, 1.0);
            double swirlStrength = 0.16 + 0.34 * distFactor;
            double inwardStrength = 0.08 + 0.24 * distFactor;
            double liftStrength = (0.02 + 0.14 * distFactor) * (0.35 + 0.65 * heightFactor);
            Vec3 force = tangent.scale(swirlStrength).add(radialIn.scale(inwardStrength)).add(0.0, liftStrength, 0.0);
            target.setDeltaMovement(target.getDeltaMovement().scale(0.78).add(force));
            target.hurtMarked = true;
            target.fallDistance = 0.0F;
            boolean insideColumn = horizontalDist <= (double)radius * 1.05 && relativeY >= -0.5 && relativeY <= (double)height + 1.0;
            if (insideColumn && (this.tickCount & 1) == 0) {
               target.hurt(this.angelic(level), 4.0F);
               target.setSecondsOnFire(3);
            }
         }
      }
   }

   private boolean canAffect(LivingEntity entity) {
      if (entity != null && entity.isAlive() && !entity.isRemoved()) {
         if (this.ownerUUID != null && this.ownerUUID.equals(entity.getUUID())) {
            return false;
         } else if (entity.getType().is(DULL_TAG)) {
            return false;
         } else {
            if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
               return false;
            }

            return !(entity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1.0);
         }
      } else {
         return false;
      }
   }

   private DamageSource angelic(ServerLevel level) {
      return new DamageSource(
         level.registryAccess()
            .registryOrThrow(Registries.DAMAGE_TYPE)
            .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "vortex_damage")))
      );
   }

   private void scourGround(ServerLevel level) {
      float radius = this.getCurrentRadius(0.0F);
      if (!(radius < 0.8F)) {
         int samples = 6;

         for (int i = 0; i < samples; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2.0;
            double dist = this.random.nextDouble() * Math.max(1.2, (double)radius * 0.8);
            int x = Mth.floor(this.getX() + Math.cos(angle) * dist);
            int z = Mth.floor(this.getZ() + Math.sin(angle) * dist);
            BlockPos ground = level.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            BlockPos breakPos = ground.below();
            BlockState state = level.getBlockState(breakPos);
            if (!state.isAir() && !(state.getDestroySpeed(level, breakPos) < 0.0F) && !state.hasBlockEntity()) {
               level.destroyBlock(breakPos, false);
            }
         }
      }
   }

   private void applySpawnScreenshake(ServerLevel level) {
      if (this.tickCount < 80) {
         double radius = Math.max(18.0, (double)this.getMaxRadius() * 6.0);
         AABB box = new AABB(
            this.getX() - radius,
            this.getY() - 8.0,
            this.getZ() - radius,
            this.getX() + radius,
            this.getY() + (double)this.getMaxHeight() + 8.0,
            this.getZ() + radius
         );

         for (ServerPlayer sp : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            double dist = (double)sp.distanceTo(this);
            if (!(dist > radius)) {
               DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new ScreenShakeS2CPacket(80, 2.0F));
            }
         }
      }
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.contains("TotalLife")) {
         this.entityData.set(TOTAL_LIFE_TICKS, tag.getInt("TotalLife"));
      }

      if (tag.contains("MaxHeight")) {
         this.entityData.set(MAX_HEIGHT, tag.getFloat("MaxHeight"));
      }

      if (tag.contains("MaxRadius")) {
         this.entityData.set(MAX_RADIUS, tag.getFloat("MaxRadius"));
      }

      if (tag.hasUUID("Owner")) {
         this.ownerUUID = tag.getUUID("Owner");
      }

      this.driftAngle = tag.getDouble("DriftAngle");
      this.driftSpeed = tag.getDouble("DriftSpeed");
      this.driftChangeCooldown = tag.getInt("DriftCD");
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putInt("TotalLife", this.getTotalLifeTicks());
      tag.putFloat("MaxHeight", this.getMaxHeight());
      tag.putFloat("MaxRadius", this.getMaxRadius());
      if (this.ownerUUID != null) {
         tag.putUUID("Owner", this.ownerUUID);
      }

      tag.putDouble("DriftAngle", this.driftAngle);
      tag.putDouble("DriftSpeed", this.driftSpeed);
      tag.putInt("DriftCD", this.driftChangeCooldown);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isAttackable() {
      return false;
   }

   protected boolean canAddPassenger(Entity passenger) {
      return false;
   }
}
