package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class NebulaBoomEntity extends Entity {
   public static final int LIFETIME = 10;
   public static final float MAX_RADIUS = 3.5F;
   private static final float MIN_NEBULA_SIZE = 0.15F;
   private static final float MAX_NEBULA_SIZE = 12.0F;
   private static final EntityDataAccessor<Float> DATA_NEBULA_SIZE = SynchedEntityData.defineId(NebulaBoomEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> DATA_OUTER_RED = SynchedEntityData.defineId(NebulaBoomEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_OUTER_GREEN = SynchedEntityData.defineId(NebulaBoomEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_OUTER_BLUE = SynchedEntityData.defineId(NebulaBoomEntity.class, EntityDataSerializers.INT);

   public NebulaBoomEntity(EntityType<? extends NebulaBoomEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public NebulaBoomEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends NebulaBoomEntity>)ThedullingModEntities.NEBULA_BOOM.get(), level);
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_NEBULA_SIZE, 1.0F);
      this.entityData.define(DATA_OUTER_RED, 255);
      this.entityData.define(DATA_OUTER_GREEN, 122);
      this.entityData.define(DATA_OUTER_BLUE, 28);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public boolean isNoGravity() {
      return true;
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public void tick() {
      super.tick();
      if (this.tickCount >= 10) {
         this.discard();
      }
   }

   public NebulaBoomEntity setNebulaVisuals(float size, int outerRed, int outerGreen, int outerBlue) {
      this.entityData.set(DATA_NEBULA_SIZE, sanitizeSize(size));
      this.entityData.set(DATA_OUTER_RED, sanitizeColor(outerRed));
      this.entityData.set(DATA_OUTER_GREEN, sanitizeColor(outerGreen));
      this.entityData.set(DATA_OUTER_BLUE, sanitizeColor(outerBlue));
      return this;
   }

   public float getNebulaSize() {
      return sanitizeSize((Float)this.entityData.get(DATA_NEBULA_SIZE));
   }

   public int getOuterRed() {
      return sanitizeColor((Integer)this.entityData.get(DATA_OUTER_RED));
   }

   public int getOuterGreen() {
      return sanitizeColor((Integer)this.entityData.get(DATA_OUTER_GREEN));
   }

   public int getOuterBlue() {
      return sanitizeColor((Integer)this.entityData.get(DATA_OUTER_BLUE));
   }

   private static float sanitizeSize(float size) {
      return !Float.isNaN(size) && !Float.isInfinite(size) ? Mth.clamp(size, 0.15F, 12.0F) : 1.0F;
   }

   private static int sanitizeColor(int value) {
      return Math.max(0, Math.min(255, value));
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.contains("NebulaSize")) {
         this.entityData.set(DATA_NEBULA_SIZE, sanitizeSize(tag.getFloat("NebulaSize")));
      }

      if (tag.contains("OuterRed")) {
         this.entityData.set(DATA_OUTER_RED, sanitizeColor(tag.getInt("OuterRed")));
      }

      if (tag.contains("OuterGreen")) {
         this.entityData.set(DATA_OUTER_GREEN, sanitizeColor(tag.getInt("OuterGreen")));
      }

      if (tag.contains("OuterBlue")) {
         this.entityData.set(DATA_OUTER_BLUE, sanitizeColor(tag.getInt("OuterBlue")));
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putFloat("NebulaSize", this.getNebulaSize());
      tag.putInt("OuterRed", this.getOuterRed());
      tag.putInt("OuterGreen", this.getOuterGreen());
      tag.putInt("OuterBlue", this.getOuterBlue());
   }
}
