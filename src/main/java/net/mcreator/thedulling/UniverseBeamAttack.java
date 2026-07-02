package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class UniverseBeamAttack {
   private static final int STAR_ABSORB_TICKS = 210;
   private static final int BEAM_START_TICKS = 210;
   private static final int BEAM_TICKS = 300;
   private static final int TOTAL_TICKS = 510;
   private static final double STARFIELD_RADIUS = 128.0;
   private static final double BEAM_LENGTH = 256.0;
   private static final double BEAM_RADIUS = 5.0;
   private static final double BEAM_END_RADIUS_MULTIPLIER = 1.12;
   private static final double BEAM_FUNNEL_LENGTH = 5.0;
   private static final double BEAM_TRACK_SPEED_PER_TICK = 0.2;
   private static final double VISUAL_PACKET_RADIUS = 384.0;
   private static final double SCREEN_SHAKE_RADIUS = 256.0;
   private static final float SCREEN_SHAKE_INTENSITY = 1.45F;
   private static final float BEAM_DAMAGE = 10.0F;
   private static final int DAMAGE_INTERVAL_TICKS = 4;
   private static final ResourceKey<DamageType> UNIVERSE_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "universe_damage")
   );
   private static final List<UniverseBeamAttack.ActiveAttack> ACTIVE = new ArrayList<>();

   private UniverseBeamAttack() {
   }

   public static UUID start(ServerLevel level, Vec3 origin, Entity target) {
      if (level != null && origin != null && target != null) {
         Vec3 targetPoint = entityCenter(target);
         RandomSource random = level.getRandom();
         UUID id = UUID.randomUUID();
         long seed = random.nextLong();
         int side = random.nextBoolean() ? 1 : -1;
         UniverseBeamAttack.ActiveAttack attack = new UniverseBeamAttack.ActiveAttack(id, level, origin, target.getId(), targetPoint, seed, side);
         ACTIVE.add(attack);
         playStartSound(level, origin);
         sendSpawnPacket(attack);
         return id;
      } else {
         return null;
      }
   }

   public static UUID start(Level level, Vec3 origin, Entity target) {
      return level instanceof ServerLevel serverLevel ? start(serverLevel, origin, target) : null;
   }

   public static UUID start(LevelAccessor world, double x, double y, double z, Entity target) {
      return world instanceof ServerLevel serverLevel ? start(serverLevel, new Vec3(x, y, z), target) : null;
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && !ACTIVE.isEmpty()) {
         Iterator<UniverseBeamAttack.ActiveAttack> iterator = ACTIVE.iterator();

         while (iterator.hasNext()) {
            UniverseBeamAttack.ActiveAttack attack = iterator.next();
            attack.tick();
            if (attack.age > 515) {
               iterator.remove();
            }
         }
      }
   }

   private static void playStartSound(ServerLevel level, Vec3 origin) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "universe_beam"));
      if (sound != null) {
         level.playSound(null, origin.x, origin.y, origin.z, sound, SoundSource.MASTER, 10.0F, 1.0F);
      }
   }

   private static void sendSpawnPacket(UniverseBeamAttack.ActiveAttack attack) {
      if (DullingNetwork.CHANNEL != null) {
         UniverseBeamS2CPacket packet = new UniverseBeamS2CPacket(
            attack.id, attack.origin, attack.targetEntityId, attack.initialTargetPoint, attack.seed, attack.side
         );
         double radiusSqr = 147456.0;

         for (ServerPlayer player : attack.level.players()) {
            if (player.distanceToSqr(attack.origin) <= radiusSqr) {
               DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
            }
         }
      }
   }

   private static void sendBeamScreenShake(UniverseBeamAttack.ActiveAttack attack) {
      if (DullingNetwork.CHANNEL != null) {
         double radiusSqr = 65536.0;

         for (ServerPlayer player : attack.level.players()) {
            if (player.distanceToSqr(attack.origin) <= radiusSqr) {
               DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(300, 1.45F));
            }
         }
      }
   }

   private static DamageSource universeDamage(ServerLevel level) {
      Reference<DamageType> holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(UNIVERSE_DAMAGE);
      return new DamageSource(holder);
   }

   private static Vec3 entityCenter(Entity entity) {
      return entity == null ? Vec3.ZERO : entity.position().add(0.0, (double)entity.getBbHeight() * 0.5, 0.0);
   }

   private static Vec3 safeDirection(Vec3 from, Vec3 to) {
      Vec3 delta = to.subtract(from);
      return delta.lengthSqr() < 1.0E-7 ? new Vec3(1.0, 0.0, 0.0) : delta.normalize();
   }

   private static Vec3 rotateAroundY(Vec3 vector, double radians) {
      double cos = Math.cos(radians);
      double sin = Math.sin(radians);
      return new Vec3(vector.x * cos - vector.z * sin, vector.y, vector.x * sin + vector.z * cos);
   }

   private static boolean hasPositiveDullAttribute(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else {
         try {
            AttributeInstance instance = entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
            return instance != null && instance.getValue() > 0.0;
         } catch (Throwable var2) {
            return false;
         }
      }
   }

   private static double beamRadiusAtDistance(double distanceAlongBeam) {
      double funnel = smooth(Mth.clamp(distanceAlongBeam / 5.0, 0.0, 1.0));
      double widen = Mth.lerp(Mth.clamp(distanceAlongBeam / 256.0, 0.0, 1.0), 1.0, 1.12);
      return 5.0 * funnel * widen;
   }

   private static double smooth(double t) {
      t = Mth.clamp(t, 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   private static final class ActiveAttack {
      private final UUID id;
      private final ServerLevel level;
      private final Vec3 origin;
      private final int targetEntityId;
      private final Vec3 initialTargetPoint;
      private final long seed;
      private final int side;
      private Vec3 aimPoint;
      private Vec3 lastKnownTargetPoint;
      private int age = 0;
      private boolean sentBeamShake = false;

      private ActiveAttack(UUID id, ServerLevel level, Vec3 origin, int targetEntityId, Vec3 initialTargetPoint, long seed, int side) {
         this.id = id;
         this.level = level;
         this.origin = origin;
         this.targetEntityId = targetEntityId;
         this.initialTargetPoint = initialTargetPoint;
         this.seed = seed;
         this.side = side;
         this.lastKnownTargetPoint = initialTargetPoint;
         this.aimPoint = computeInitialAimPoint(origin, initialTargetPoint, side);
      }

      private void tick() {
         if (this.age == 210 && !this.sentBeamShake) {
            this.sentBeamShake = true;
            UniverseBeamAttack.sendBeamScreenShake(this);
         }

         if (this.age >= 210 && this.age < 510) {
            this.updateAimPoint();
            int beamAge = this.age - 210;
            if (beamAge % 4 == 0) {
               this.damageEntitiesInsideBeam();
            }
         }

         this.age++;
      }

      private void updateAimPoint() {
         Entity target = this.level.getEntity(this.targetEntityId);
         if (target != null && !target.isRemoved() && target.isAlive()) {
            this.lastKnownTargetPoint = UniverseBeamAttack.entityCenter(target);
         }

         Vec3 delta = this.lastKnownTargetPoint.subtract(this.aimPoint);
         double distance = delta.length();
         if (!(distance <= 0.2) && !(distance < 1.0E-6)) {
            this.aimPoint = this.aimPoint.add(delta.scale(0.2 / distance));
         } else {
            this.aimPoint = this.lastKnownTargetPoint;
         }
      }

      private void damageEntitiesInsideBeam() {
         Vec3 direction = UniverseBeamAttack.safeDirection(this.origin, this.aimPoint);
         Vec3 end = this.origin.add(direction.scale(256.0));
         AABB box = new AABB(
               Math.min(this.origin.x, end.x),
               Math.min(this.origin.y, end.y),
               Math.min(this.origin.z, end.z),
               Math.max(this.origin.x, end.x),
               Math.max(this.origin.y, end.y),
               Math.max(this.origin.z, end.z)
            )
            .inflate(7.6000000000000005);
         DamageSource source = UniverseBeamAttack.universeDamage(this.level);

         for (LivingEntity entity : this.level.getEntitiesOfClass(LivingEntity.class, box, entityx -> entityx != null && entityx.isAlive())) {
            if (!UniverseBeamAttack.hasPositiveDullAttribute(entity)) {
               Vec3 point = UniverseBeamAttack.entityCenter(entity);
               Vec3 fromOrigin = point.subtract(this.origin);
               double along = fromOrigin.dot(direction);
               if (!(along < 0.0) && !(along > 256.0)) {
                  Vec3 closest = this.origin.add(direction.scale(along));
                  double radius = UniverseBeamAttack.beamRadiusAtDistance(along) + (double)entity.getBbWidth() * 0.35;
                  if (point.distanceToSqr(closest) <= radius * radius) {
                     entity.hurt(source, 10.0F);
                  }
               }
            }
         }
      }

      private static Vec3 computeInitialAimPoint(Vec3 origin, Vec3 targetPoint, int side) {
         Vec3 baseDirection = UniverseBeamAttack.safeDirection(origin, targetPoint);
         double distance = Math.max(1.0, origin.distanceTo(targetPoint));
         double minimumAngle = Math.asin(Mth.clamp(6.5 / distance, 0.0, 0.95));
         double angle = Math.max(Math.toRadians(30.0), minimumAngle);
         Vec3 rotated = UniverseBeamAttack.rotateAroundY(baseDirection, angle * (double)side);
         if (rotated.lengthSqr() < 1.0E-7) {
            rotated = new Vec3((double)side, 0.0, 0.0);
         }

         return origin.add(rotated.normalize().scale(distance));
      }
   }
}
