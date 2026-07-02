package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.UmbralBlackHoleEntity;
import net.mcreator.thedulling.entity.UmbraphileEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public final class UmbraphileBossLogic {
   private UmbraphileBossLogic() {
   }

   public static void tick(UmbraphileEntity self, ServerLevel serverLevel) {
      if (self.getBlackHoleCooldown() > 0) {
         self.setBlackHoleCooldown(self.getBlackHoleCooldown() - 1);
      }

      if (self.getTeleportCooldown() > 0) {
         self.setTeleportCooldown(self.getTeleportCooldown() - 1);
      }

      LivingEntity target = self.getTarget();
      if (self.getBlackHoleTelegraphTicks() > 0) {
         int total = 100;
         int remaining = self.getBlackHoleTelegraphTicks();
         int elapsed = 100 - remaining;
         self.getNavigation().stop();
         self.setDeltaMovement(0.0, self.getDeltaMovement().y * 0.5, 0.0);
         if (!self.isBlackHoleSpawnedThisCast() && elapsed >= 40) {
            spawnChargingBlackHole(self, serverLevel);
         }

         self.setBlackHoleTelegraphTicks(--remaining);
         if (remaining <= 0) {
            if (serverLevel.getEntity(self.getActiveBlackHoleId()) instanceof UmbralBlackHoleEntity bh && bh.isAlive()) {
               launchBlackHole(self, bh, target);

               for (int i = 0; i < 5; i++) {
                  LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(serverLevel);
                  if (bolt != null) {
                     double ox = (self.getRandom().nextDouble() - 0.5) * 6.0;
                     double oz = (self.getRandom().nextDouble() - 0.5) * 6.0;
                     bolt.moveTo(bh.getX() + ox, bh.getY(), bh.getZ() + oz);
                     bolt.setVisualOnly(true);
                     serverLevel.addFreshEntity(bolt);
                  }
               }
            }

            self.setBlackHoleCooldown(600);
            self.setBlackHoleSpawnedThisCast(false);
            self.setActiveBlackHoleId(-1);
         }
      } else if (target != null && target.isAlive() && self.getBlackHoleCooldown() <= 0 && self.hasLineOfSight(target) && self.distanceToSqr(target) <= 1024.0) {
         self.resetBlackHoleCastState();
         self.setBlackHoleTelegraphTicks(100);
         Component msg = Component.literal("JUDGEMENT.").withStyle(ChatFormatting.AQUA);

         for (ServerPlayer player : serverLevel.players()) {
            player.sendSystemMessage(msg);
         }

         SoundEvent judgementSound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "judgement"));
         if (judgementSound != null) {
            serverLevel.playSound(null, self.getX(), self.getY(), self.getZ(), judgementSound, SoundSource.HOSTILE, 5.0F, 1.0F);
         }
      }

      if (self.getBlackHoleTelegraphTicks() <= 0) {
         if (target != null && target.isAlive()) {
            double distSqr = self.distanceToSqr(target);
            if (self.getTeleportCooldown() <= 0 && (distSqr > 256.0 || !self.hasLineOfSight(target)) && teleportTowards(self, target)) {
               self.setTeleportCooldown(40);
            }
         } else if (self.getTeleportCooldown() <= 0 && self.getRandom().nextInt(200) == 0) {
            randomTeleportAroundSelf(self);
            self.setTeleportCooldown(60);
         }
      }
   }

   private static void spawnChargingBlackHole(UmbraphileEntity self, ServerLevel serverLevel) {
      EntityType<UmbralBlackHoleEntity> blackHoleType = (EntityType<UmbralBlackHoleEntity>)ThedullingModEntities.UMBRAL_BLACK_HOLE.get();
      UmbralBlackHoleEntity bh = (UmbralBlackHoleEntity)blackHoleType.create(serverLevel);
      if (bh == null) {
         self.setBlackHoleSpawnedThisCast(true);
      } else {
         Vec3 look = self.getViewVector(1.0F);
         double spawnDistance = 2.0;
         double sx = self.getX() + look.x * spawnDistance;
         double sy = self.getY(1.0) + look.y * spawnDistance;
         double sz = self.getZ() + look.z * spawnDistance;
         bh.moveTo(sx, sy, sz, self.getYRot(), self.getXRot());
         bh.setOwner(self);
         bh.setDeltaMovement(Vec3.ZERO);
         serverLevel.addFreshEntity(bh);
         self.setActiveBlackHoleId(bh.getId());
         self.setBlackHoleSpawnedThisCast(true);
      }
   }

   private static void launchBlackHole(UmbraphileEntity self, UmbralBlackHoleEntity bh, LivingEntity target) {
      Vec3 direction;
      if (target != null && target.isAlive()) {
         Vec3 from = bh.position();
         Vec3 to = target.getEyePosition();
         direction = to.subtract(from);
      } else {
         direction = self.getViewVector(1.0F);
      }

      if (direction.lengthSqr() <= 1.0E-6) {
         direction = self.getViewVector(1.0F);
      }

      bh.setTravelDirection(direction);
   }

   private static void randomTeleportAroundSelf(UmbraphileEntity self) {
      double dx = self.getX() + (self.getRandom().nextDouble() - 0.5) * 32.0;
      double dz = self.getZ() + (self.getRandom().nextDouble() - 0.5) * 32.0;
      double dy = self.getY();
      if (self.randomTeleport(dx, dy, dz, true)) {
         playTeleportSound(self);
      }
   }

   private static boolean teleportTowards(UmbraphileEntity self, LivingEntity target) {
      double tx = target.getX();
      double ty = target.getY();
      double tz = target.getZ();

      for (int i = 0; i < 8; i++) {
         double dx = tx + (self.getRandom().nextDouble() - 0.5) * 8.0;
         double dz = tz + (self.getRandom().nextDouble() - 0.5) * 8.0;
         if (self.randomTeleport(dx, ty, dz, true)) {
            playTeleportSound(self);
            return true;
         }
      }

      return false;
   }

   private static void playTeleportSound(UmbraphileEntity self) {
      self.level().playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.4F);
   }
}
