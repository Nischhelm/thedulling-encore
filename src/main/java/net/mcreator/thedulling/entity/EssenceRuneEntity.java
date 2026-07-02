package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.mcreator.thedulling.init.ThedullingModSounds;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class EssenceRuneEntity extends Entity {
   private static final int MAX_AGE = 6000;

   public EssenceRuneEntity(EntityType<? extends EssenceRuneEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public void tick() {
      super.tick();
      this.setDeltaMovement(Vec3.ZERO);
      this.setNoGravity(true);
      if (!this.level().isClientSide) {
         if (this.tickCount > 6000) {
            this.discard();
         } else {
            List<Player> players = this.level()
               .getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(0.18), playerx -> playerx.isAlive() && !playerx.isSpectator());
            if (!players.isEmpty()) {
               Player player = players.get(0);
               cleanseNegativeEffects(player);
               if (this.level() instanceof ServerLevel serverLevel) {
                  this.emitCollectionParticles(serverLevel);
               }

               float pitch = 0.5F + this.random.nextFloat() * 0.1F;
               this.level()
                  .playSound(
                     null, this.getX(), this.getY(), this.getZ(), (SoundEvent)ThedullingModSounds.DRIFTERTELEPORT.get(), SoundSource.PLAYERS, 0.85F, pitch
                  );
               this.discard();
            }
         }
      }
   }

   private void emitCollectionParticles(ServerLevel level) {
      double x = this.getX();
      double y = this.getY() + 0.55;
      double z = this.getZ();
      level.sendParticles((SimpleParticleType)ThedullingModParticleTypes.RIPPLE.get(), x, y, z, 18, 0.32, 0.28, 0.32, 0.025);
      level.sendParticles((SimpleParticleType)ThedullingModParticleTypes.DRIFTERWARP.get(), x, y, z, 28, 0.42, 0.38, 0.42, 0.035);
   }

   private static void cleanseNegativeEffects(Player player) {
      List<MobEffect> toRemove = new ArrayList<>();

      for (MobEffectInstance instance : player.getActiveEffects()) {
         MobEffect effect = instance.getEffect();
         if (!effect.isBeneficial()) {
            toRemove.add(effect);
         }
      }

      for (MobEffect effect : toRemove) {
         player.removeEffect(effect);
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean isNoGravity() {
      return true;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
