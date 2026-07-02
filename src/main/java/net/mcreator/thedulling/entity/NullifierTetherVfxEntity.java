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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class NullifierTetherVfxEntity extends Entity {
   public static final EntityDataAccessor<Optional<UUID>> NULLIFIER_UUID = SynchedEntityData.defineId(
      NullifierTetherVfxEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   public static final EntityDataAccessor<Optional<UUID>> HEART_UUID = SynchedEntityData.defineId(
      NullifierTetherVfxEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );

   public NullifierTetherVfxEntity(SpawnEntity packet, Level world) {
      this((EntityType<NullifierTetherVfxEntity>)ThedullingModEntities.NULLIFIER_TETHER_VFX.get(), world);
   }

   public NullifierTetherVfxEntity(EntityType<NullifierTetherVfxEntity> type, Level world) {
      super(type, world);
      this.noPhysics = true;
   }

   protected void defineSynchedData() {
      this.entityData.define(NULLIFIER_UUID, Optional.empty());
      this.entityData.define(HEART_UUID, Optional.empty());
   }

   public void setLinks(UUID nullifierUUID, UUID heartUUID) {
      this.entityData.set(NULLIFIER_UUID, nullifierUUID == null ? Optional.empty() : Optional.of(nullifierUUID));
      this.entityData.set(HEART_UUID, heartUUID == null ? Optional.empty() : Optional.of(heartUUID));
   }

   public Optional<UUID> getNullifierUUID() {
      return (Optional<UUID>)this.entityData.get(NULLIFIER_UUID);
   }

   public Optional<UUID> getHeartUUID() {
      return (Optional<UUID>)this.entityData.get(HEART_UUID);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void tick() {
      super.tick();
      this.noPhysics = true;
      this.setDeltaMovement(0.0, 0.0, 0.0);
      if (this.level() instanceof ServerLevel serverLevel) {
         Optional var10 = this.getNullifierUUID();
         Optional heartUUID = this.getHeartUUID();
         if (var10.isPresent() && heartUUID.isPresent()) {
            Entity anchorEntity = serverLevel.getEntity((UUID)var10.get());
            if (serverLevel.getEntity((UUID)heartUUID.get()) instanceof NullifierHeartEntity heart && heart.isAlive()) {
               boolean valid = false;
               if (anchorEntity instanceof NullifierEntity nullifier) {
                  valid = nullifier.isAlive() && nullifier.isShadowForm() && !heart.isTotemHeart();
               } else if (anchorEntity instanceof ServerPlayer player) {
                  valid = player.isAlive()
                     && heart.isTotemHeart()
                     && heart.getTotemOwnerUUID().isPresent()
                     && heart.getTotemOwnerUUID().get().equals(player.getUUID())
                     && heart.distanceToSqr(player) <= 4096.0
                     && playerHasNullifierTotem(player);
               }

               if (!valid) {
                  this.discard();
                  return;
               }

               this.setPos(anchorEntity.getX(), anchorEntity.getY() + (double)anchorEntity.getBbHeight() * 0.5, anchorEntity.getZ());
               return;
            }

            this.discard();
         } else {
            this.discard();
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

   protected void readAdditionalSaveData(CompoundTag compound) {
   }

   protected void addAdditionalSaveData(CompoundTag compound) {
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isAttackable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public EntityDimensions getDimensions(Pose pose) {
      return EntityDimensions.scalable(0.1F, 0.1F);
   }

   public boolean shouldRenderAtSqrDistance(double distanceSqr) {
      return distanceSqr < 8192.0;
   }
}
