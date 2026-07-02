package net.mcreator.thedulling.entity;

import java.util.UUID;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

public class HypernovaExplosionEntity extends Entity {
   private static final int LIFETIME_TICKS = 32;
   private static final double MAX_RADIUS = 24.0;
   private static final ResourceKey<DamageType> HYPERNOVA_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "hypernova_damage")
   );
   private UUID ownerUUID;
   private boolean burstDone = false;

   public HypernovaExplosionEntity(EntityType<? extends HypernovaExplosionEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public HypernovaExplosionEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends HypernovaExplosionEntity>)ThedullingModEntities.HYPERNOVA_EXPLOSION.get(), level);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void defineSynchedData() {
   }

   public void setExplosionOwner(LivingEntity owner) {
      this.ownerUUID = owner == null ? null : owner.getUUID();
   }

   public LivingEntity getExplosionOwner() {
      if (this.ownerUUID != null && this.level() instanceof ServerLevel serverLevel) {
         return serverLevel.getEntity(this.ownerUUID) instanceof LivingEntity living ? living : null;
      } else {
         return null;
      }
   }

   public void tick() {
      this.baseTick();
      if (!this.level().isClientSide) {
         if (!this.burstDone) {
            this.burstDone = true;
            this.doInitialBurst();
         }

         float prevP = Mth.clamp((float)(this.tickCount - 1) / 32.0F, 0.0F, 1.0F);
         float currP = Mth.clamp((float)this.tickCount / 32.0F, 0.0F, 1.0F);
         double prevRadius = 24.0 * (double)easeOut(prevP);
         double currRadius = 24.0 * (double)easeOut(currP);
         this.clearShell(prevRadius, currRadius);
         if (this.tickCount >= 32) {
            this.discard();
         }
      }
   }

   private void sendImpactScreenShake() {
      if (this.level() instanceof ServerLevel level) {
         double shakeRange = 32.0;
         double shakeRangeSqr = shakeRange * shakeRange;

         for (ServerPlayer player : level.players()) {
            if (!(player.distanceToSqr(this.position()) > shakeRangeSqr)) {
               DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(34, 1.15F));
            }
         }
      }
   }

   private void doInitialBurst() {
      this.level()
         .playSound(
            null,
            this.getX(),
            this.getY(),
            this.getZ(),
            (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "hypernova")),
            SoundSource.HOSTILE,
            5.0F,
            1.0F
         );
      this.sendImpactScreenShake();
      AABB box = new AABB(this.getX() - 24.0, this.getY() - 24.0, this.getZ() - 24.0, this.getX() + 24.0, this.getY() + 24.0, this.getZ() + 24.0);
      DamageSource source = this.makeDamageSource();

      for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && !e.isRemoved())) {
         if (!(target.distanceToSqr(this.getX(), this.getY(), this.getZ()) > 576.0)) {
            float damage = Math.max(1.0F, target.getMaxHealth() * 0.5F);
            target.hurt(source, damage);
         }
      }
   }

   private DamageSource makeDamageSource() {
      Reference<DamageType> holder = this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(HYPERNOVA_DAMAGE);
      LivingEntity owner = this.getExplosionOwner();
      return owner != null ? new DamageSource(holder, owner, this) : new DamageSource(holder, this);
   }

   private void clearShell(double prevRadius, double currRadius) {
      if (this.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
         int r = Mth.ceil(currRadius);
         double prevSq = prevRadius * prevRadius;
         double currSq = currRadius * currRadius;
         int baseX = Mth.floor(this.getX());
         int baseY = Mth.floor(this.getY());
         int baseZ = Mth.floor(this.getZ());
         MutableBlockPos pos = new MutableBlockPos();

         for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
               for (int z = -r; z <= r; z++) {
                  double d2 = (double)(x * x + y * y + z * z);
                  if (!(d2 > currSq) && !(d2 <= prevSq)) {
                     pos.set(baseX + x, baseY + y, baseZ + z);
                     BlockState state = this.level().getBlockState(pos);
                     if (!state.isAir()
                        && !state.hasBlockEntity()
                        && this.level().getBlockEntity(pos) == null
                        && !(state.getDestroySpeed(this.level(), pos) < 0.0F)) {
                        this.level().setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                     }
                  }
               }
            }
         }
      }
   }

   public float getVisualRadius(float partialTick) {
      float p = Mth.clamp(((float)this.tickCount + partialTick) / 32.0F, 0.0F, 1.0F);
      return (float)(24.0 * (double)easeOut(p));
   }

   public float getVisualAlpha(float partialTick) {
      float p = Mth.clamp(((float)this.tickCount + partialTick) / 32.0F, 0.0F, 1.0F);
      return 1.0F - easeOut(p);
   }

   private static float easeOut(float p) {
      return 1.0F - (float)Math.pow((double)(1.0F - p), 3.0);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.hasUUID("OwnerUUID")) {
         this.ownerUUID = tag.getUUID("OwnerUUID");
      }

      this.burstDone = tag.getBoolean("BurstDone");
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      if (this.ownerUUID != null) {
         tag.putUUID("OwnerUUID", this.ownerUUID);
      }

      tag.putBoolean("BurstDone", this.burstDone);
   }

   public boolean isNoGravity() {
      return true;
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return true;
   }
}
