package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.SycophantEntity;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

public class SycophantCastingSystem {
   public static final String IDLE_CLOSED = "idlefaceclosed";
   public static final String IDLE_OPEN = "idlefaceopen";
   private static final String PD_WAS_CASTING = "SycWasCasting";
   private static final String PD_SHAKE_CD = "SycShakeCooldown";
   private static final double SHAKE_RADIUS = 24.0;
   private static final float SHAKE_INTENSITY = 1.0F;
   private static final int SHAKE_REFRESH_EVERY = 10;
   private static final int SHAKE_PACKET_TICKS = 14;

   public static void tickServer(SycophantEntity mob) {
      if (mob != null) {
         if (!mob.level().isClientSide) {
            ServerLevel level = (ServerLevel)mob.level();
            boolean casting = mob.isCasting();
            CompoundTag pd = mob.getPersistentData();
            boolean wasCasting = pd.getBoolean("SycWasCasting");
            if (casting && !wasCasting) {
               level.playSound(
                  null,
                  mob.blockPosition(),
                  (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "sycocast")),
                  SoundSource.HOSTILE,
                  5.0F,
                  1.0F
               );
               sendShakeToNearby(level, mob, 14, 1.0F);
               pd.putInt("SycShakeCooldown", 10);
            }

            if (!casting && wasCasting) {
               sendShakeStopToNearby(level, mob);
               pd.remove("SycShakeCooldown");
            }

            pd.putBoolean("SycWasCasting", casting);
            if (casting) {
               if (!"idlefaceopen".equals(mob.getIdleLoopAnim())) {
                  mob.setIdleLoopAnim("idlefaceopen");
               }

               spawnCastingParticles(level, mob);
               int cd = pd.getInt("SycShakeCooldown");
               if (cd <= 0) {
                  sendShakeToNearby(level, mob, 14, 1.0F);
                  pd.putInt("SycShakeCooldown", 10);
               } else {
                  pd.putInt("SycShakeCooldown", cd - 1);
               }
            } else if (!"idlefaceclosed".equals(mob.getIdleLoopAnim())) {
               mob.setIdleLoopAnim("idlefaceclosed");
            }
         }
      }
   }

   public static void setCasting(SycophantEntity mob, boolean casting) {
      if (mob != null) {
         mob.setCasting(casting);
      }
   }

   private static void spawnCastingParticles(ServerLevel level, SycophantEntity mob) {
      if (mob.getRandom().nextInt(4) == 0) {
         double x = mob.getX() + (mob.getRandom().nextDouble() - 0.5) * 3.0;
         double y = mob.getY() + (mob.getRandom().nextDouble() - 0.5) * 3.0;
         double z = mob.getZ() + (mob.getRandom().nextDouble() - 0.5) * 3.0;
         level.sendParticles((SimpleParticleType)ThedullingModParticleTypes.EYE.get(), x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }

   private static void sendShakeToNearby(ServerLevel level, SycophantEntity mob, int ticks, float intensity) {
      for (ServerPlayer p : level.getEntitiesOfClass(
         ServerPlayer.class, mob.getBoundingBox().inflate(24.0), px -> px.isAlive() && px.distanceToSqr(mob) <= 576.0
      )) {
         ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> p), new ScreenShakeS2CPacket(ticks, intensity));
      }
   }

   private static void sendShakeStopToNearby(ServerLevel level, SycophantEntity mob) {
      for (ServerPlayer p : level.getEntitiesOfClass(
         ServerPlayer.class, mob.getBoundingBox().inflate(24.0), px -> px.isAlive() && px.distanceToSqr(mob) <= 576.0
      )) {
         ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> p), new ScreenShakeStopS2CPacket());
      }
   }
}
