package net.mcreator.thedulling.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class HolyBladeEntity extends Entity {
   public static final float CORE_RADIUS = 0.25F;
   public static final float BLADE_RADIUS = 0.18F;
   public static final float BLADE_LENGTH = 1.5F;
   public static final double SPEED = 0.34;
   public static final int MAX_LIFE_TICKS = 120;
   public static final int DAMAGE_INTERVAL = 4;
   public static final float DAMAGE_PER_PULSE = 10.0F;
   private static final double BLADE_HIT_RADIUS = 0.24000000715255737;
   private static final ResourceKey<DamageType> ANGELIC_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "angelic_damage")
   );
   private UUID ownerUuid;
   private final Map<Integer, Integer> lastHitTickByEntity = new HashMap<>();

   public HolyBladeEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends HolyBladeEntity>)ThedullingModEntities.HOLY_BLADE.get(), level);
   }

   public HolyBladeEntity(EntityType<? extends HolyBladeEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void setOwnerPlayer(ServerPlayer player) {
      if (player != null) {
         this.ownerUuid = player.getUUID();
      }
   }

   public UUID getOwnerUuid() {
      return this.ownerUuid;
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.hasUUID("Owner")) {
         this.ownerUuid = tag.getUUID("Owner");
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      if (this.ownerUuid != null) {
         tag.putUUID("Owner", this.ownerUuid);
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return EntityDimensions.scalable(0.5F, 0.5F);
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isNoGravity() {
      return true;
   }

   public void tick() {
      super.tick();
      Vec3 start = this.position();
      Vec3 motion = this.getDeltaMovement();
      if (motion.lengthSqr() < 1.0E-7) {
         if (!this.level().isClientSide && this.tickCount >= 120) {
            this.discard();
         }
      } else {
         Vec3 end = start.add(motion);
         this.updateRotationFromMotion(motion);
         if (this.level() instanceof ServerLevel serverLevel) {
            BlockHitResult blockHit = serverLevel.clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, this));
            if (blockHit.getType() != Type.MISS) {
               this.setPos(blockHit.getLocation());
               this.discard();
               return;
            }

            this.setPos(end);
            this.damageAtCurrentBlade(serverLevel);
            if (this.tickCount >= 120) {
               this.discard();
            }
         } else {
            this.setPos(end);
         }
      }
   }

   private void damageAtCurrentBlade(ServerLevel level) {
      Vec3 forward = getHolyBladeForward(this);
      if (!(forward.lengthSqr() < 1.0E-7)) {
         Vec3 bladeAxis = getHolyBladeAxisFromForward(forward);
         double halfSpan = 1.75;
         Vec3 center = this.position();
         Vec3 negativeTip = center.add(bladeAxis.scale(-halfSpan));
         Vec3 positiveTip = center.add(bladeAxis.scale(halfSpan));
         AABB searchBox = new AABB(negativeTip, positiveTip).inflate(0.24000000715255737);
         Entity owner = this.ownerUuid != null ? level.getPlayerByUUID(this.ownerUuid) : null;
         DamageSource source = this.angelicDamage(level);

         for (LivingEntity target : level.getEntitiesOfClass(
            LivingEntity.class, searchBox, targetx -> targetx != null && targetx.isAlive() && !targetx.isRemoved() && !targetx.isSpectator()
         )) {
            if (this.ownerUuid == null || !this.ownerUuid.equals(target.getUUID())) {
               if (owner instanceof LivingEntity) {
                  LivingEntity livingOwner = (LivingEntity)owner;
                  if (target.isAlliedTo(livingOwner)) {
                     continue;
                  }
               }

               int lastTick = this.lastHitTickByEntity.getOrDefault(target.getId(), -9999);
               if (this.tickCount - lastTick >= 4 && intersectsBlade(target, negativeTip, positiveTip, 0.24000000715255737) && target.hurt(source, 10.0F)) {
                  this.lastHitTickByEntity.put(target.getId(), this.tickCount);
               }
            }
         }
      }
   }

   public static Vec3 getHolyBladeForward(Entity entity) {
      Vec3 motion = entity.getDeltaMovement();
      return motion.lengthSqr() > 1.0E-7 ? motion.normalize() : Vec3.directionFromRotation(entity.getXRot(), entity.getYRot()).normalize();
   }

   public static Vec3 getHolyBladeAxisFromForward(Vec3 forward) {
      if (forward != null && !(forward.lengthSqr() < 1.0E-7)) {
         forward = forward.normalize();
         Vec3 reference = Math.abs(forward.y) > 0.85 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
         Vec3 axis = forward.cross(reference);
         if (axis.lengthSqr() < 1.0E-7) {
            axis = new Vec3(1.0, 0.0, 0.0);
         }

         return axis.normalize();
      } else {
         return new Vec3(1.0, 0.0, 0.0);
      }
   }

   private static boolean intersectsBlade(LivingEntity target, Vec3 a, Vec3 b, double radius) {
      AABB box = target.getBoundingBox().inflate(radius);
      return box.contains(a) || box.contains(b) || box.clip(a, b).isPresent();
   }

   private DamageSource angelicDamage(ServerLevel level) {
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ANGELIC_DAMAGE));
   }

   private void updateRotationFromMotion(Vec3 motion) {
      if (!(motion.lengthSqr() < 1.0E-7)) {
         double horiz = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
         this.setYRot((float)(Mth.atan2(motion.z, motion.x) * (180.0 / Math.PI)));
         this.setXRot((float)(-(Mth.atan2(motion.y, horiz) * (180.0 / Math.PI))));
         this.yRotO = this.getYRot();
         this.xRotO = this.getXRot();
      }
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 4096.0;
   }
}
