package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

public final class AdapticonBlackHoleAttack {
   private static final int BLACK_HOLE_SUMMON_SHAKE_TICKS = 60;
   private static final float BLACK_HOLE_SUMMON_SHAKE_INTENSITY = 1.8F;

   private AdapticonBlackHoleAttack() {
   }

   public static void start(TheAdapticonEntity self, ServerLevel level) {
      spawnAndLaunchBlackHole(self, level);
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level, int t) {
      if (t >= 40) {
         AdapticonBaseAttackController.endCurrentAttack(self);
      }
   }

   private static void sendBlackHoleSummonShake(TheAdapticonEntity self, ServerLevel level, Vec3 center) {
      double range = Math.max(1.0, self.getAttributeValue(Attributes.FOLLOW_RANGE));
      double rangeSqr = range * range;

      for (ServerPlayer player : level.players()) {
         if (!player.isSpectator() && !(player.position().distanceToSqr(center) > rangeSqr)) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(60, 1.8F));
         }
      }
   }

   private static void spawnAndLaunchBlackHole(TheAdapticonEntity self, ServerLevel level) {
      EntityType<UmbralBlackHoleEntity> blackHoleType = (EntityType<UmbralBlackHoleEntity>)ThedullingModEntities.UMBRAL_BLACK_HOLE.get();
      UmbralBlackHoleEntity bh = (UmbralBlackHoleEntity)blackHoleType.create(level);
      if (bh != null) {
         Vec3 look = self.getViewVector(1.0F);
         double spawnDistance = 2.0;
         double sx = self.getX() + look.x * spawnDistance;
         double sy = self.getY(1.0) + look.y * spawnDistance;
         double sz = self.getZ() + look.z * spawnDistance;
         bh.moveTo(sx, sy, sz, self.getYRot(), self.getXRot());
         bh.setOwner(self);
         bh.setDeltaMovement(Vec3.ZERO);
         level.addFreshEntity(bh);
         sendBlackHoleSummonShake(self, level, bh.position());
         LivingEntity target = self.getTarget();
         Vec3 direction;
         if (target != null && target.isAlive()) {
            direction = target.getEyePosition().subtract(bh.position());
         } else {
            direction = self.getViewVector(1.0F);
         }

         if (direction.lengthSqr() <= 1.0E-6) {
            direction = self.getViewVector(1.0F);
         }

         bh.setTravelDirection(direction);

         for (int i = 0; i < 5; i++) {
            LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
               double ox = (self.getRandom().nextDouble() - 0.5) * 6.0;
               double oz = (self.getRandom().nextDouble() - 0.5) * 6.0;
               bolt.moveTo(bh.getX() + ox, bh.getY(), bh.getZ() + oz);
               bolt.setVisualOnly(true);
               level.addFreshEntity(bolt);
            }
         }
      }
   }
}
