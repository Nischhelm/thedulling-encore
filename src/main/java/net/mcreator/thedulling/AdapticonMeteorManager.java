package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class AdapticonMeteorManager {
   private static final int POST_IMPACT_LINGER_TICKS = 30;
   private static final Map<ResourceKey<Level>, List<AdapticonMeteorManager.MeteorSequence>> ACTIVE = new HashMap<>();

   private AdapticonMeteorManager() {
   }

   public static void start(ServerLevel level, ServerPlayer targetPlayer) {
      start(level, targetPlayer, (EntityType<?>)ThedullingModEntities.THE_ADAPTICON.get());
   }

   public static void startStain(ServerLevel level, ServerPlayer targetPlayer) {
      start(level, targetPlayer, (EntityType<?>)ThedullingModEntities.STAIN.get());
   }

   public static void start(ServerLevel level, ServerPlayer targetPlayer, EntityType<?> spawnType) {
      if (level != null && targetPlayer != null) {
         startAt(level, targetPlayer.position(), spawnType);
      }
   }

   public static void startAt(ServerLevel level, Vec3 impactPos) {
      startAt(level, impactPos, (EntityType<?>)ThedullingModEntities.THE_ADAPTICON.get());
   }

   public static void startAtStain(ServerLevel level, Vec3 impactPos) {
      startAt(level, impactPos, (EntityType<?>)ThedullingModEntities.STAIN.get());
   }

   public static void startAt(ServerLevel level, Vec3 impactPos, EntityType<?> spawnType) {
      if (level != null && impactPos != null) {
         double startY = (double)level.getMaxBuildHeight() - 1.0;
         Vec3 startPos = new Vec3(impactPos.x, startY, impactPos.z);
         int fallTicks = Math.max(22, Mth.ceil((startY - impactPos.y) / 4.75));
         float verticalYawDeg = level.random.nextFloat() * 360.0F;
         AdapticonMeteorManager.MeteorSequence seq = new AdapticonMeteorManager.MeteorSequence(
            UUID.randomUUID(), startPos, impactPos, level.getGameTime(), fallTicks, verticalYawDeg, spawnType
         );
         ACTIVE.computeIfAbsent(level.dimension(), k -> new ArrayList<>()).add(seq);
         sendFxPacket(level, seq);
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            List<AdapticonMeteorManager.MeteorSequence> list = ACTIVE.get(level.dimension());
            if (list != null && !list.isEmpty()) {
               long now = level.getGameTime();
               list.removeIf(seq -> tickSequence(level, seq, now));
               if (list.isEmpty()) {
                  ACTIVE.remove(level.dimension());
               }
            }
         }
      }
   }

   private static boolean tickSequence(ServerLevel level, AdapticonMeteorManager.MeteorSequence seq, long now) {
      if (!seq.impacted && now >= seq.startTick + (long)seq.fallTicks) {
         doImpact(level, seq);
      }

      return seq.impacted ? now >= seq.startTick + (long)seq.fallTicks + 30L : false;
   }

   private static void doImpact(ServerLevel level, AdapticonMeteorManager.MeteorSequence seq) {
      seq.impacted = true;
      level.playSound(
         null,
         seq.impactPos.x,
         seq.impactPos.y,
         seq.impactPos.z,
         SoundEvents.GENERIC_EXPLODE,
         SoundSource.HOSTILE,
         32.0F,
         0.72F + level.random.nextFloat() * 0.1F
      );
      level.playSound(null, seq.impactPos.x, seq.impactPos.y, seq.impactPos.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 32.0F, 0.4F);
      spawnMeteorPayload(level, seq.impactPos, seq.spawnType);
   }

   private static void spawnMeteorPayload(ServerLevel level, Vec3 impactPos, EntityType<?> spawnType) {
      if (spawnType != null) {
         Entity spawned = spawnType.create(level);
         if (spawned != null) {
            spawned.moveTo(impactPos.x, impactPos.y + 2.0, impactPos.z, level.random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(spawned);
            ServerPlayer nearest = findNearestSurvivalPlayer(level, impactPos, 128.0);
            if (nearest != null && spawned instanceof Mob mob) {
               mob.setTarget(nearest);
            }
         }
      }
   }

   private static ServerPlayer findNearestSurvivalPlayer(ServerLevel level, Vec3 pos, double range) {
      ServerPlayer best = null;
      double bestDist = range * range;

      for (ServerPlayer player : level.players()) {
         if (!player.isSpectator() && !player.isCreative() && player.isAlive()) {
            double dist = player.distanceToSqr(pos);
            if (dist < bestDist) {
               bestDist = dist;
               best = player;
            }
         }
      }

      return best;
   }

   private static void sendFxPacket(ServerLevel level, AdapticonMeteorManager.MeteorSequence seq) {
      double rangeSqr = 25600.0;

      for (ServerPlayer player : level.players()) {
         if (!(player.distanceToSqr(seq.impactPos) > rangeSqr)) {
            DullingNetwork.CHANNEL
               .send(
                  PacketDistributor.PLAYER.with(() -> player),
                  new AdapticonMeteorFxS2CPacket(seq.id, seq.startPos, seq.impactPos, seq.startTick, seq.fallTicks, seq.verticalYawDeg)
               );
         }
      }
   }

   private static final class MeteorSequence {
      private final UUID id;
      private final Vec3 startPos;
      private final Vec3 impactPos;
      private final long startTick;
      private final int fallTicks;
      private final float verticalYawDeg;
      private final EntityType<?> spawnType;
      private boolean impacted = false;

      private MeteorSequence(UUID id, Vec3 startPos, Vec3 impactPos, long startTick, int fallTicks, float verticalYawDeg, EntityType<?> spawnType) {
         this.id = id;
         this.startPos = startPos;
         this.impactPos = impactPos;
         this.startTick = startTick;
         this.fallTicks = fallTicks;
         this.verticalYawDeg = verticalYawDeg;
         this.spawnType = spawnType;
      }
   }
}
