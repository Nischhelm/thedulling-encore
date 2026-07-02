package net.mcreator.thedulling.entity;

import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

public class ConsumptionVortexEntity extends Entity {
   public static final int LIFE_TICKS = 240;
   public static final int GROW_TICKS = 20;
   public static final int SHRINK_TICKS = 20;
   public static final float FULL_RADIUS = 1.5F;
   public static final double PULL_RADIUS = 8.0;
   public static final float CONSUME_HP_THRESHOLD = 20.0F;
   public static final float OWNER_HEAL = 4.0F;
   @Nullable
   private UUID ownerUUID;

   public ConsumptionVortexEntity(EntityType<? extends ConsumptionVortexEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.hasUUID("Owner")) {
         this.ownerUUID = tag.getUUID("Owner");
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      if (this.ownerUUID != null) {
         tag.putUUID("Owner", this.ownerUUID);
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public boolean isNoGravity() {
      return true;
   }

   public boolean canChangeDimensions() {
      return false;
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public void setOwnerUUID(@Nullable UUID ownerUUID) {
      this.ownerUUID = ownerUUID;
   }

   @Nullable
   public UUID getOwnerUUID() {
      return this.ownerUUID;
   }

   @Nullable
   public Player getOwnerPlayer() {
      return this.ownerUUID != null && this.level() instanceof ServerLevel serverLevel ? serverLevel.getPlayerByUUID(this.ownerUUID) : null;
   }

   public void tick() {
      super.tick();
      this.noPhysics = true;
      this.setNoGravity(true);
      this.setDeltaMovement(Vec3.ZERO);
      if (this.tickCount >= 240) {
         this.discard();
      } else if (!this.level().isClientSide()) {
         ServerLevel serverLevel = (ServerLevel)this.level();
         if ((this.tickCount & 3) == 0) {
            this.spawnOuterShellParticles(serverLevel);
         }

         double r = 8.0;
         AABB area = new AABB(this.getX() - r, this.getY() - r, this.getZ() - r, this.getX() + r, this.getY() + r, this.getZ() + r);
         List<Entity> nearby = this.level().getEntities(this, area, e -> e.isAlive() && e != this && !(e instanceof Player));
         float currentRadius = this.getVisualOuterRadius(1.0F);
         Vec3 center = this.position();

         for (Entity entity : nearby) {
            if (this.canPull(entity)) {
               Vec3 entityCenter = entity.position().add(0.0, (double)entity.getBbHeight() * 0.5, 0.0);
               Vec3 towardCenter = center.subtract(entityCenter);
               double dist = towardCenter.length();
               if (!(dist < 1.0E-4) && !(dist > 8.0)) {
                  if (dist > (double)currentRadius) {
                     double strength = 0.025 + (1.0 - dist / 8.0) * 0.05;
                     Vec3 pull = towardCenter.normalize().scale(strength);
                     entity.setDeltaMovement(entity.getDeltaMovement().add(pull));
                     entity.hurtMarked = true;
                     entity.fallDistance = 0.0F;
                  } else if (entity instanceof LivingEntity) {
                     LivingEntity living = (LivingEntity)entity;
                     if (living.getHealth() < 20.0F) {
                        boolean wasAlive = living.isAlive();
                        living.hurt(this.level().damageSources().magic(), Float.MAX_VALUE);
                        if (living.isAlive()) {
                           living.kill();
                        }

                        if (wasAlive && !living.isAlive()) {
                           Player owner = this.getOwnerPlayer();
                           if (owner != null && owner.isAlive()) {
                              owner.heal(4.0F);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean canPull(Entity entity) {
      if (!(entity.getBbHeight() > 3.0F) && !(entity.getBbWidth() > 2.0F)) {
         if (entity instanceof LivingEntity living && living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1.0) {
            return false;
         }

         return true;
      } else {
         return false;
      }
   }

   private void spawnOuterShellParticles(ServerLevel serverLevel) {
      float radius = this.getVisualOuterRadius(1.0F);
      if (!(radius <= 0.01F)) {
         for (int i = 0; i < 2; i++) {
            double theta = this.random.nextDouble() * (Math.PI * 2);
            double yUnit = this.random.nextDouble() * 2.0 - 1.0;
            double horiz = Math.sqrt(1.0 - yUnit * yUnit);
            double shell = (double)radius * (0.9 + this.random.nextDouble() * 0.15);
            double x = this.getX() + Math.cos(theta) * horiz * shell;
            double y = this.getY() + yUnit * shell;
            double z = this.getZ() + Math.sin(theta) * horiz * shell;
            serverLevel.sendParticles((SimpleParticleType)ThedullingModParticleTypes.EYE.get(), x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
         }
      }
   }

   public float getVisualOuterRadius(float partialTick) {
      return 1.5F * this.getLifeScale(partialTick);
   }

   public float getVisualAlphaScale(float partialTick) {
      return this.getLifeScale(partialTick);
   }

   private float getLifeScale(float partialTick) {
      float age = (float)this.tickCount + partialTick;
      float in = Mth.clamp(age / 20.0F, 0.0F, 1.0F);
      float out = Mth.clamp((240.0F - age) / 20.0F, 0.0F, 1.0F);
      float scale = Math.min(in, out);
      return scale * scale * (3.0F - 2.0F * scale);
   }
}
