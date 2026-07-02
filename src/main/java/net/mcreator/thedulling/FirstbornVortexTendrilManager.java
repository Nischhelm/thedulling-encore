package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.entity.FirstbornAvatarEntity;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class FirstbornVortexTendrilManager {
   private static final double SEND_RANGE = 224.0;
   private static final double SEND_RANGE_SQ = 50176.0;
   private static final String GRABBED_TAG = "FirstbornTendrilGrabbed";
   private static final int TENDRIL_START_STAGGER_TICKS = 3;
   private static final Map<UUID, FirstbornVortexTendrilManager.TendrilStaggerState> STAGGER_STATES = new HashMap<>();
   private static int NEXT_ID = 1;
   private static final Map<ResourceKey<Level>, List<FirstbornVortexTendrilManager.TendrilInstance>> ACTIVE = new HashMap<>();

   private FirstbornVortexTendrilManager() {
   }

   public static int extendToPosition(FirstbornAvatarEntity firstborn, Vec3 targetPos, int extendTicks, int holdTicks, int retractTicks) {
      if (firstborn != null && !firstborn.level().isClientSide && firstborn.level() instanceof ServerLevel level && targetPos != null) {
         FirstbornVortexTendrilManager.TendrilInstance instance = FirstbornVortexTendrilManager.TendrilInstance.visualPosition(
            nextId(), firstborn, targetPos, randomRootNormal(firstborn), extendTicks, holdTicks, retractTicks
         );
         add(level, instance);
         return instance.id;
      } else {
         return -1;
      }
   }

   public static int extendToEntityVisual(FirstbornAvatarEntity firstborn, LivingEntity target, int extendTicks, int holdTicks, int retractTicks) {
      if (firstborn != null && target != null && !firstborn.level().isClientSide && firstborn.level() instanceof ServerLevel level) {
         FirstbornVortexTendrilManager.TendrilInstance var7 = FirstbornVortexTendrilManager.TendrilInstance.visualEntity(
            nextId(), firstborn, target, randomRootNormal(firstborn), extendTicks, holdTicks, retractTicks
         );
         add(level, var7);
         return var7.id;
      } else {
         return -1;
      }
   }

   public static int grabAndConsume(
      FirstbornAvatarEntity firstborn, LivingEntity target, int extendTicks, int holdTicks, int retractTicks, double pullStrength, float healOnConsume
   ) {
      if (firstborn != null && target != null && !firstborn.level().isClientSide && firstborn.level() instanceof ServerLevel level) {
         target.getPersistentData().putBoolean("FirstbornTendrilGrabbed", true);
         FirstbornVortexTendrilManager.TendrilInstance var10 = FirstbornVortexTendrilManager.TendrilInstance.grabConsume(
            nextId(), firstborn, target, randomRootNormal(firstborn), extendTicks, holdTicks, retractTicks, pullStrength, healOnConsume
         );
         add(level, var10);
         return var10.id;
      } else {
         return -1;
      }
   }

   public static int leashTarget(
      FirstbornAvatarEntity firstborn, LivingEntity target, int extendTicks, int holdTicks, int retractTicks, double leashPullDistance
   ) {
      if (firstborn == null || target == null || firstborn.level().isClientSide || !(firstborn.level() instanceof ServerLevel level)) {
         return -1;
      } else if (!target.isAlive() || target.isRemoved()) {
         return -1;
      } else if (isEntityGrabbedByFirstbornTendril(target)) {
         return -1;
      } else {
         target.getPersistentData().putBoolean("FirstbornTendrilGrabbed", true);
         FirstbornVortexTendrilManager.TendrilInstance instance = FirstbornVortexTendrilManager.TendrilInstance.leashPull(
            nextId(), firstborn, target, randomRootNormal(firstborn), extendTicks, holdTicks, retractTicks, 2.25, leashPullDistance
         );
         add(level, instance);
         return instance.id;
      }
   }

   public static boolean isEntityGrabbedByFirstbornTendril(Entity entity) {
      return entity != null && entity.getPersistentData().getBoolean("FirstbornTendrilGrabbed");
   }

   private static int nextId() {
      int id = NEXT_ID++;
      if (NEXT_ID < 0) {
         NEXT_ID = 1;
      }

      return id;
   }

   private static void add(ServerLevel level, FirstbornVortexTendrilManager.TendrilInstance instance) {
      instance.startDelayTicks = reserveStartDelay(level, instance.ownerUuid);
      ACTIVE.computeIfAbsent(level.dimension(), key -> new ArrayList<>()).add(instance);
      if (instance.startDelayTicks <= 0) {
         startTendril(level, instance);
      }
   }

   private static int reserveStartDelay(ServerLevel level, UUID ownerUuid) {
      if (ownerUuid == null) {
         return 0;
      } else {
         long now = level.getGameTime();
         FirstbornVortexTendrilManager.TendrilStaggerState state = STAGGER_STATES.computeIfAbsent(
            ownerUuid, uuid -> new FirstbornVortexTendrilManager.TendrilStaggerState()
         );
         if (state.gameTime != now) {
            state.gameTime = now;
            state.callsThisTick = 0;
         }

         int delay = state.callsThisTick * 3;
         state.callsThisTick++;
         return delay;
      }
   }

   private static void startTendril(ServerLevel level, FirstbornVortexTendrilManager.TendrilInstance instance) {
      if (!instance.started) {
         instance.started = true;
         playTendrilStartSound(level, instance);
         sendAdd(level, instance);
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && event.getServer() != null) {
         for (ServerLevel level : event.getServer().getAllLevels()) {
            List<FirstbornVortexTendrilManager.TendrilInstance> list = ACTIVE.get(level.dimension());
            if (list != null && !list.isEmpty()) {
               Iterator<FirstbornVortexTendrilManager.TendrilInstance> iterator = list.iterator();

               while (iterator.hasNext()) {
                  FirstbornVortexTendrilManager.TendrilInstance instance = iterator.next();
                  if (!tick(level, instance)) {
                     cleanup(level, instance);
                     iterator.remove();
                  }
               }
            }
         }
      }
   }

   private static boolean tick(ServerLevel level, FirstbornVortexTendrilManager.TendrilInstance instance) {
      if (level.getEntity(instance.ownerUuid) instanceof FirstbornAvatarEntity firstborn && firstborn.isAlive() && !firstborn.isRemoved()) {
         if (!instance.started) {
            if (instance.startDelayTicks > 0) {
               instance.startDelayTicks--;
               return true;
            }

            startTendril(level, instance);
         }

         instance.age++;
         if (instance.consumeTarget) {
            tickConsumePull(level, firstborn, instance);
         } else if (instance.leashTarget) {
            tickLeashPull(level, firstborn, instance);
         }

         return instance.age <= instance.totalTicks() + 2;
      }

      return false;
   }

   private static void tickConsumePull(ServerLevel level, FirstbornAvatarEntity firstborn, FirstbornVortexTendrilManager.TendrilInstance instance) {
      if (level.getEntity(instance.targetUuid) instanceof LivingEntity target && target.isAlive() && !target.isRemoved()) {
         Vec3 ownerCenter = firstborn.position().add(0.0, (double)firstborn.getBbHeight() * 0.5, 0.0);
         Vec3 root = ownerCenter.add(instance.rootNormal.scale((double)firstborn.getVortexRadius() * 0.96));
         Vec3 targetPoint = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         Vec3 tip = computeTip(root, targetPoint, instance.age, instance);
         if (instance.age >= instance.extendTicks) {
            Vec3 desiredFeet = tip.subtract(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            target.teleportTo(desiredFeet.x, desiredFeet.y, desiredFeet.z);
            target.setDeltaMovement(Vec3.ZERO);
            target.hurtMarked = true;
            target.hasImpulse = true;
            target.fallDistance = 0.0F;
         } else {
            Vec3 delta = tip.subtract(targetPoint);
            if (delta.lengthSqr() > 1.0E-7) {
               Vec3 pull = delta.normalize().scale(instance.pullStrength * 0.35);
               target.setDeltaMovement(target.getDeltaMovement().scale(0.35).add(pull));
               target.hurtMarked = true;
            }
         }

         if (firstborn.getBoundingBox().inflate(0.45).intersects(target.getBoundingBox()) || instance.age >= instance.totalTicks() - 2) {
            consume(level, firstborn, target, instance);
         }

         return;
      }

      instance.consumedOrLost = true;
   }

   private static void tickLeashPull(ServerLevel level, FirstbornAvatarEntity firstborn, FirstbornVortexTendrilManager.TendrilInstance instance) {
      if (level.getEntity(instance.targetUuid) instanceof LivingEntity target && target.isAlive() && !target.isRemoved()) {
         Vec3 ownerCenter = firstborn.position().add(0.0, (double)firstborn.getBbHeight() * 0.5, 0.0);
         Vec3 root = ownerCenter.add(instance.rootNormal.scale((double)firstborn.getVortexRadius() * 0.96));
         Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         if (instance.age < instance.extendTicks) {
            Vec3 tip = computeTip(root, targetCenter, instance.age, instance);
            Vec3 delta = tip.subtract(targetCenter);
            if (delta.lengthSqr() > 1.0E-7) {
               target.setDeltaMovement(target.getDeltaMovement().scale(0.15).add(delta.normalize().scale(instance.pullStrength)));
               target.hurtMarked = true;
               target.hasImpulse = true;
            }

            target.fallDistance = 0.0F;
            return;
         }

         if (instance.leashPullStartCenter == null) {
            instance.leashPullStartCenter = targetCenter;
            instance.leashDestinationCenter = computeLeashDestinationCenter(firstborn, targetCenter, instance.leashPullDistance);
         }

         int pullDuration = Math.max(1, instance.holdTicks + instance.retractTicks);
         double progress = smooth((double)(instance.age - instance.extendTicks) / (double)pullDuration);
         Vec3 desiredCenter = lerpVec(instance.leashPullStartCenter, instance.leashDestinationCenter, progress);
         Vec3 desiredFeet = desiredCenter.subtract(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         target.teleportTo(desiredFeet.x, desiredFeet.y, desiredFeet.z);
         target.setDeltaMovement(Vec3.ZERO);
         target.hurtMarked = true;
         target.hasImpulse = true;
         target.fallDistance = 0.0F;
         return;
      }

      instance.consumedOrLost = true;
   }

   private static Vec3 computeLeashDestinationCenter(FirstbornAvatarEntity firstborn, Vec3 targetCenter, double leashPullDistance) {
      Vec3 ownerCenter = firstborn.position().add(0.0, (double)firstborn.getBbHeight() * 0.5, 0.0);
      Vec3 away = targetCenter.subtract(ownerCenter);
      if (away.lengthSqr() < 1.0E-7) {
         away = new Vec3(1.0, 0.0, 0.0);
      }

      double distance = Math.max(2.0, leashPullDistance);
      return ownerCenter.add(away.normalize().scale(distance));
   }

   private static void consume(ServerLevel level, FirstbornAvatarEntity firstborn, LivingEntity target, FirstbornVortexTendrilManager.TendrilInstance instance) {
      if (!instance.consumedOrLost) {
         instance.consumedOrLost = true;
         target.getPersistentData().remove("FirstbornTendrilGrabbed");
         target.discard();
         if (instance.healOnConsume > 0.0F && firstborn.getHealth() < firstborn.getMaxHealth()) {
            firstborn.heal(instance.healOnConsume);
         }

         playSound(
            level,
            firstborn.position().add(0.0, (double)firstborn.getBbHeight() * 0.5, 0.0),
            "devourcrunch",
            2.0F,
            0.88F + firstborn.getRandom().nextFloat() * 0.24F
         );
      }
   }

   private static void cleanup(ServerLevel level, FirstbornVortexTendrilManager.TendrilInstance instance) {
      Entity target = level.getEntity(instance.targetUuid);
      if (target != null) {
         target.getPersistentData().remove("FirstbornTendrilGrabbed");
      }

      if (instance.started) {
         sendRemove(level, instance);
      }
   }

   private static Vec3 computeTip(Vec3 root, Vec3 target, int age, FirstbornVortexTendrilManager.TendrilInstance instance) {
      if (age < instance.extendTicks) {
         double p = smooth((double)age / (double)instance.extendTicks);
         return lerpVec(root, target, p);
      } else {
         int holdEnd = instance.extendTicks + instance.holdTicks;
         if (age < holdEnd) {
            return target;
         } else {
            double p = smooth((double)(age - holdEnd) / (double)instance.retractTicks);
            return lerpVec(target, root, p);
         }
      }
   }

   private static void sendAdd(ServerLevel level, FirstbornVortexTendrilManager.TendrilInstance instance) {
      if (level.getEntity(instance.ownerUuid) instanceof FirstbornAvatarEntity firstborn) {
         Entity target = level.getEntity(instance.targetUuid);
         int targetEntityId = target == null ? -1 : target.getId();
         Vec3 targetPos = instance.fixedTargetPos;
         if (target instanceof LivingEntity living) {
            targetPos = living.position().add(0.0, (double)living.getBbHeight() * 0.5, 0.0);
         }

         FirstbornVortexTendrilS2CPacket packet = FirstbornVortexTendrilS2CPacket.add(
            instance.id,
            firstborn.getId(),
            targetEntityId,
            targetPos.x,
            targetPos.y,
            targetPos.z,
            instance.rootNormal.x,
            instance.rootNormal.y,
            instance.rootNormal.z,
            instance.extendTicks,
            instance.holdTicks,
            instance.retractTicks,
            instance.seed
         );

         for (ServerPlayer player : level.players()) {
            if (!(player.distanceToSqr(firstborn) > 50176.0)) {
               DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
            }
         }
      }
   }

   private static void sendRemove(ServerLevel level, FirstbornVortexTendrilManager.TendrilInstance instance) {
      Entity owner = level.getEntity(instance.ownerUuid);
      Vec3 pos = owner != null ? owner.position() : instance.fixedTargetPos;
      FirstbornVortexTendrilS2CPacket packet = FirstbornVortexTendrilS2CPacket.remove(instance.id);

      for (ServerPlayer player : level.players()) {
         if (!(player.position().distanceToSqr(pos) > 50176.0)) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
         }
      }
   }

   private static void playSound(ServerLevel level, Vec3 pos, String soundName, float volume, float pitch) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", soundName));
      if (sound != null) {
         level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.HOSTILE, volume, pitch);
      }
   }

   private static void playTendrilStartSound(ServerLevel level, FirstbornVortexTendrilManager.TendrilInstance instance) {
      Entity owner = level.getEntity(instance.ownerUuid);
      Vec3 pos = instance.fixedTargetPos;
      float pitch = 0.86F + level.random.nextFloat() * 0.28F;
      if (owner instanceof FirstbornAvatarEntity firstborn) {
         pos = firstborn.position().add(0.0, (double)firstborn.getBbHeight() * 0.5, 0.0);
         pitch = 0.86F + firstborn.getRandom().nextFloat() * 0.28F;
      }

      playSound(level, pos, "firstborntendrilmono", 3.0F, pitch);
   }

   private static Vec3 randomRootNormal(FirstbornAvatarEntity firstborn) {
      double y = -0.45 + firstborn.getRandom().nextDouble() * 1.35;
      double angle = firstborn.getRandom().nextDouble() * Math.PI * 2.0;
      double flat = Math.sqrt(Math.max(0.0, 1.0 - y * y));
      Vec3 normal = new Vec3(Math.cos(angle) * flat, y, Math.sin(angle) * flat);
      return normal.lengthSqr() < 1.0E-7 ? new Vec3(0.0, -1.0, 0.0) : normal.normalize();
   }

   private static Vec3 lerpVec(Vec3 a, Vec3 b, double t) {
      t = Mth.clamp(t, 0.0, 1.0);
      return new Vec3(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t);
   }

   private static double smooth(double t) {
      t = Mth.clamp(t, 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   private static final class TendrilInstance {
      final int id;
      final UUID ownerUuid;
      final UUID targetUuid;
      final Vec3 fixedTargetPos;
      final Vec3 rootNormal;
      final int extendTicks;
      final int holdTicks;
      final int retractTicks;
      final long seed;
      final boolean consumeTarget;
      final double pullStrength;
      final float healOnConsume;
      final boolean leashTarget;
      final double leashPullDistance;
      int age = 0;
      int startDelayTicks = 0;
      boolean started = false;
      boolean consumedOrLost = false;
      Vec3 leashPullStartCenter = null;
      Vec3 leashDestinationCenter = null;

      private TendrilInstance(
         int id,
         FirstbornAvatarEntity owner,
         UUID targetUuid,
         Vec3 fixedTargetPos,
         Vec3 rootNormal,
         int extendTicks,
         int holdTicks,
         int retractTicks,
         long seed,
         boolean consumeTarget,
         double pullStrength,
         float healOnConsume,
         boolean leashTarget,
         double leashPullDistance
      ) {
         this.id = id;
         this.ownerUuid = owner.getUUID();
         this.targetUuid = targetUuid;
         this.fixedTargetPos = fixedTargetPos;
         this.rootNormal = rootNormal;
         this.extendTicks = Math.max(1, extendTicks);
         this.holdTicks = Math.max(0, holdTicks);
         this.retractTicks = Math.max(1, retractTicks);
         this.seed = seed;
         this.consumeTarget = consumeTarget;
         this.pullStrength = pullStrength;
         this.healOnConsume = healOnConsume;
         this.leashTarget = leashTarget;
         this.leashPullDistance = Math.max(2.0, leashPullDistance);
      }

      static FirstbornVortexTendrilManager.TendrilInstance visualPosition(
         int id, FirstbornAvatarEntity owner, Vec3 targetPos, Vec3 rootNormal, int extendTicks, int holdTicks, int retractTicks
      ) {
         return new FirstbornVortexTendrilManager.TendrilInstance(
            id,
            owner,
            new UUID(0L, 0L),
            targetPos,
            rootNormal,
            extendTicks,
            holdTicks,
            retractTicks,
            owner.getRandom().nextLong(),
            false,
            0.0,
            0.0F,
            false,
            0.0
         );
      }

      static FirstbornVortexTendrilManager.TendrilInstance visualEntity(
         int id, FirstbornAvatarEntity owner, LivingEntity target, Vec3 rootNormal, int extendTicks, int holdTicks, int retractTicks
      ) {
         Vec3 targetPos = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         return new FirstbornVortexTendrilManager.TendrilInstance(
            id,
            owner,
            target.getUUID(),
            targetPos,
            rootNormal,
            extendTicks,
            holdTicks,
            retractTicks,
            owner.getRandom().nextLong(),
            false,
            0.0,
            0.0F,
            false,
            0.0
         );
      }

      static FirstbornVortexTendrilManager.TendrilInstance grabConsume(
         int id,
         FirstbornAvatarEntity owner,
         LivingEntity target,
         Vec3 rootNormal,
         int extendTicks,
         int holdTicks,
         int retractTicks,
         double pullStrength,
         float healOnConsume
      ) {
         Vec3 targetPos = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         return new FirstbornVortexTendrilManager.TendrilInstance(
            id,
            owner,
            target.getUUID(),
            targetPos,
            rootNormal,
            extendTicks,
            holdTicks,
            retractTicks,
            owner.getRandom().nextLong(),
            true,
            pullStrength,
            healOnConsume,
            false,
            0.0
         );
      }

      static FirstbornVortexTendrilManager.TendrilInstance leashPull(
         int id,
         FirstbornAvatarEntity owner,
         LivingEntity target,
         Vec3 rootNormal,
         int extendTicks,
         int holdTicks,
         int retractTicks,
         double pullStrength,
         double leashPullDistance
      ) {
         Vec3 targetPos = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         return new FirstbornVortexTendrilManager.TendrilInstance(
            id,
            owner,
            target.getUUID(),
            targetPos,
            rootNormal,
            extendTicks,
            holdTicks,
            retractTicks,
            owner.getRandom().nextLong(),
            false,
            pullStrength,
            0.0F,
            true,
            leashPullDistance
         );
      }

      int totalTicks() {
         return this.extendTicks + this.holdTicks + this.retractTicks;
      }
   }

   private static final class TendrilStaggerState {
      long gameTime = Long.MIN_VALUE;
      int callsThisTick = 0;
   }
}
