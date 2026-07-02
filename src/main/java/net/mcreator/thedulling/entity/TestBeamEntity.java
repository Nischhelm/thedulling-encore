package net.mcreator.thedulling.entity;

import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class TestBeamEntity extends Entity {
   private static final EntityDataAccessor<Float> END_X = SynchedEntityData.defineId(TestBeamEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> END_Y = SynchedEntityData.defineId(TestBeamEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> END_Z = SynchedEntityData.defineId(TestBeamEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DIR_X = SynchedEntityData.defineId(TestBeamEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DIR_Y = SynchedEntityData.defineId(TestBeamEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> DIR_Z = SynchedEntityData.defineId(TestBeamEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> ORIGIN_OFF_X = SynchedEntityData.defineId(TestBeamEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> ORIGIN_OFF_Y = SynchedEntityData.defineId(TestBeamEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> ORIGIN_OFF_Z = SynchedEntityData.defineId(TestBeamEntity.class, EntityDataSerializers.FLOAT);
   private UUID ownerUUID;
   private int lifeTicks = 20;
   private float range = 64.0F;
   private float explosionPower = 5.0F;
   private static final float MAX_EXPLOSION_DAMAGE = 50.0F;

   public TestBeamEntity(EntityType<?> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public void setExplosionPower(float power) {
      this.explosionPower = Math.max(0.0F, power);
   }

   public TestBeamEntity(SpawnEntity packet, Level level) {
      this((EntityType<?>)ThedullingModEntities.TEST_BEAM.get(), level);
   }

   protected void defineSynchedData() {
      this.entityData.define(END_X, 0.0F);
      this.entityData.define(END_Y, 0.0F);
      this.entityData.define(END_Z, 0.0F);
      this.entityData.define(DIR_X, 1.0F);
      this.entityData.define(DIR_Y, 0.0F);
      this.entityData.define(DIR_Z, 0.0F);
      this.entityData.define(ORIGIN_OFF_X, 0.0F);
      this.entityData.define(ORIGIN_OFF_Y, 0.0F);
      this.entityData.define(ORIGIN_OFF_Z, 0.0F);
   }

   public void setOriginOffset(double x, double y, double z) {
      this.entityData.set(ORIGIN_OFF_X, (float)x);
      this.entityData.set(ORIGIN_OFF_Y, (float)y);
      this.entityData.set(ORIGIN_OFF_Z, (float)z);
   }

   public void init(LivingEntity owner, int seconds, float range) {
      this.ownerUUID = owner.getUUID();
      this.lifeTicks = Math.max(1, seconds) * 20;
      this.range = Math.max(1.0F, range);
      Vec3 dir = owner.getLookAngle().normalize();
      this.entityData.set(DIR_X, (float)dir.x);
      this.entityData.set(DIR_Y, (float)dir.y);
      this.entityData.set(DIR_Z, (float)dir.z);
      Vec3 start = owner.getEyePosition(1.0F);
      this.setPos(start.x, start.y, start.z);
      Vec3 end = this.computeBeamEnd(start, dir);
      this.setEnd(end);
   }

   private void setEnd(Vec3 end) {
      this.entityData.set(END_X, (float)end.x);
      this.entityData.set(END_Y, (float)end.y);
      this.entityData.set(END_Z, (float)end.z);
   }

   public Vec3 getEnd() {
      return new Vec3(
         (double)((Float)this.entityData.get(END_X)).floatValue(),
         (double)((Float)this.entityData.get(END_Y)).floatValue(),
         (double)((Float)this.entityData.get(END_Z)).floatValue()
      );
   }

   public Vec3 getDir() {
      return new Vec3(
            (double)((Float)this.entityData.get(DIR_X)).floatValue(),
            (double)((Float)this.entityData.get(DIR_Y)).floatValue(),
            (double)((Float)this.entityData.get(DIR_Z)).floatValue()
         )
         .normalize();
   }

   private LivingEntity getOwnerLiving() {
      if (this.ownerUUID == null) {
         return null;
      } else if (this.level() instanceof ServerLevel sl) {
         return sl.getEntity(this.ownerUUID) instanceof LivingEntity le ? le : null;
      } else {
         return null;
      }
   }

   public void tick() {
      super.tick();
      LivingEntity owner = this.getOwnerLiving();
      if (owner != null && owner.isAlive()) {
         Vec3 start = owner.getEyePosition(1.0F)
            .add(
               (double)((Float)this.entityData.get(ORIGIN_OFF_X)).floatValue(),
               (double)((Float)this.entityData.get(ORIGIN_OFF_Y)).floatValue(),
               (double)((Float)this.entityData.get(ORIGIN_OFF_Z)).floatValue()
            );
         this.setPos(start.x, start.y, start.z);
         Vec3 dir = owner.getLookAngle().normalize();
         this.entityData.set(DIR_X, (float)dir.x);
         this.entityData.set(DIR_Y, (float)dir.y);
         this.entityData.set(DIR_Z, (float)dir.z);
         Vec3 end = this.computeBeamEnd(start, dir);
         this.setEnd(end);
         if (!this.level().isClientSide) {
            this.lifeTicks--;
            if (this.lifeTicks <= 0) {
               this.doHereticExplosion(end);
               this.discard();
            }
         }
      } else {
         if (!this.level().isClientSide) {
            this.discard();
         }
      }
   }

   private void doHereticExplosion(Vec3 center) {
      if (this.level() instanceof ServerLevel sl) {
         float power = this.explosionPower;
         double damageRadius = (double)power * 2.0;
         ExplosionDamageCalculator noEntityDamage = new ExplosionDamageCalculator() {
            public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
               return false;
            }
         };
         sl.explode(null, null, noEntityDamage, center.x, center.y, center.z, power, false, ExplosionInteraction.MOB);
         DamageSource heretic = sl.damageSources().magic();
         AABB box = new AABB(
            center.x - damageRadius,
            center.y - damageRadius,
            center.z - damageRadius,
            center.x + damageRadius,
            center.y + damageRadius,
            center.z + damageRadius
         );

         for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, ent -> ent.isAlive())) {
            AttributeInstance dullInst = e.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
            if (dullInst == null || !(dullInst.getValue() > 0.0)) {
               double distSqr = e.distanceToSqr(center);
               double maxSqr = damageRadius * damageRadius;
               if (!(distSqr > maxSqr)) {
                  double dist = Math.sqrt(distSqr) / damageRadius;
                  double exposure = (double)Explosion.getSeenPercent(center, e);
                  double impact = (1.0 - dist) * exposure;
                  if (!(impact <= 0.0)) {
                     float raw = (float)((impact * impact + impact) / 2.0 * 7.0 * damageRadius + 1.0);
                     float capped = Math.min(50.0F, raw);
                     if (capped > 0.0F) {
                        e.hurt(heretic, capped);
                     }
                  }
               }
            }
         }
      }
   }

   private Vec3 computeBeamEnd(Vec3 start, Vec3 dir) {
      Vec3 end = start.add(dir.scale((double)this.range));
      BlockHitResult blockHit = this.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, this));
      return blockHit.getType() != Type.MISS ? blockHit.getLocation() : end;
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.hasUUID("Owner")) {
         this.ownerUUID = tag.getUUID("Owner");
      }

      this.lifeTicks = tag.getInt("Life");
      this.range = tag.getFloat("Range");
      this.entityData.set(DIR_X, tag.getFloat("DirX"));
      this.entityData.set(DIR_Y, tag.getFloat("DirY"));
      this.entityData.set(DIR_Z, tag.getFloat("DirZ"));
      this.entityData.set(END_X, tag.getFloat("EndX"));
      this.entityData.set(END_Y, tag.getFloat("EndY"));
      this.entityData.set(END_Z, tag.getFloat("EndZ"));
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      if (this.ownerUUID != null) {
         tag.putUUID("Owner", this.ownerUUID);
      }

      tag.putInt("Life", this.lifeTicks);
      tag.putFloat("Range", this.range);
      tag.putFloat("DirX", (Float)this.entityData.get(DIR_X));
      tag.putFloat("DirY", (Float)this.entityData.get(DIR_Y));
      tag.putFloat("DirZ", (Float)this.entityData.get(DIR_Z));
      tag.putFloat("EndX", (Float)this.entityData.get(END_X));
      tag.putFloat("EndY", (Float)this.entityData.get(END_Y));
      tag.putFloat("EndZ", (Float)this.entityData.get(END_Z));
   }

   public boolean isPickable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public boolean shouldRenderAtSqrDistance(double dist) {
      return dist < 65536.0;
   }
}
