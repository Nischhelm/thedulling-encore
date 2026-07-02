package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.network.SpawnDeathstormS2CPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DeathstormManager {
   private static final Map<ResourceKey<Level>, List<DeathstormManager.ActiveStorm>> ACTIVE = new HashMap<>();

   public static void start(ServerLevel level, Mob owner, DeathstormManager.Settings settings) {
      if (level != null && owner != null && settings != null) {
         DeathstormManager.Settings s = settings.copy().sanitize();
         ACTIVE.computeIfAbsent(level.dimension(), k -> new ArrayList<>()).add(new DeathstormManager.ActiveStorm(owner, s));
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "deathstorm"));
         if (sound != null) {
            level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), sound, SoundSource.HOSTILE, 2.0F, 0.95F + level.random.nextFloat() * 0.1F);
         }

         DullingNetwork.CHANNEL
            .send(
               PacketDistributor.NEAR.with(() -> new TargetPoint(owner.getX(), owner.getY(), owner.getZ(), s.viewDistance, level.dimension())),
               new SpawnDeathstormS2CPacket(owner.getId(), s.radius, s.explodeDelayTicks, s.outroTicks)
            );
      }
   }

   @SubscribeEvent
   public static void onServerTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            List<DeathstormManager.ActiveStorm> list = ACTIVE.get(level.dimension());
            if (list != null && !list.isEmpty()) {
               Iterator<DeathstormManager.ActiveStorm> it = list.iterator();

               while (it.hasNext()) {
                  DeathstormManager.ActiveStorm storm = it.next();
                  if (storm.owner != null && storm.owner.isAlive() && !storm.owner.isRemoved()) {
                     if (!storm.exploded && storm.age == storm.settings.explodeDelayTicks) {
                        explode(level, storm);
                        storm.exploded = true;
                     }

                     storm.age++;
                     if (storm.age >= storm.settings.totalTicks()) {
                        it.remove();
                     }
                  } else {
                     it.remove();
                  }
               }

               if (list.isEmpty()) {
                  ACTIVE.remove(level.dimension());
               }
            }
         }
      }
   }

   private static void explode(ServerLevel level, DeathstormManager.ActiveStorm storm) {
      Mob owner = storm.owner;
      level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 2.0F, 0.3F);
      spawnSoulFan(level, owner, storm.settings);
   }

   private static void spawnSoulFan(ServerLevel level, Mob owner, DeathstormManager.Settings settings) {
      Vec3 origin = owner.position().add(0.0, (double)owner.getBbHeight() * 0.55, 0.0);
      LivingEntity target = owner.getTarget();
      Vec3 baseDir;
      if (target != null && target.isAlive()) {
         baseDir = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0).subtract(origin);
      } else {
         baseDir = owner.getLookAngle();
      }

      if (baseDir.lengthSqr() < 1.0E-8) {
         baseDir = new Vec3(0.0, 0.0, 1.0);
      } else {
         baseDir = baseDir.normalize();
      }

      double[] yawOffsetsDeg = new double[]{-18.0, -12.0, -6.0, 0.0, 6.0, 12.0, 18.0};

      for (double yawOffsetDeg : yawOffsetsDeg) {
         Entity entity = ((EntityType)ThedullingModEntities.TORTURED_SOUL.get()).create(level);
         if (entity != null) {
            Vec3 shotDir = rotateYaw(baseDir, yawOffsetDeg).normalize();
            entity.moveTo(origin.x, origin.y, origin.z, owner.getYRot(), owner.getXRot());
            if (entity instanceof Projectile projectile) {
               projectile.setOwner(owner);
               projectile.shoot(shotDir.x, shotDir.y, shotDir.z, settings.projectileSpeed, 0.0F);
            } else {
               entity.setDeltaMovement(shotDir.scale((double)settings.projectileSpeed));
            }

            level.addFreshEntity(entity);
         }
      }
   }

   private static Vec3 rotateYaw(Vec3 vec, double degrees) {
      double rad = Math.toRadians(degrees);
      double cos = Math.cos(rad);
      double sin = Math.sin(rad);
      double x = vec.x * cos - vec.z * sin;
      double z = vec.x * sin + vec.z * cos;
      return new Vec3(x, vec.y, z);
   }

   private static class ActiveStorm {
      private final Mob owner;
      private final DeathstormManager.Settings settings;
      private int age = 0;
      private boolean exploded = false;

      private ActiveStorm(Mob owner, DeathstormManager.Settings settings) {
         this.owner = owner;
         this.settings = settings;
      }
   }

   public static class Settings {
      private double radius = 2.5;
      private int explodeDelayTicks = 20;
      private int outroTicks = 10;
      private float projectileSpeed = 0.5F;
      private double viewDistance = 160.0;

      public DeathstormManager.Settings radius(double value) {
         this.radius = value;
         return this;
      }

      public DeathstormManager.Settings explodeDelayTicks(int value) {
         this.explodeDelayTicks = value;
         return this;
      }

      public DeathstormManager.Settings outroTicks(int value) {
         this.outroTicks = value;
         return this;
      }

      public DeathstormManager.Settings projectileSpeed(float value) {
         this.projectileSpeed = value;
         return this;
      }

      public DeathstormManager.Settings viewDistance(double value) {
         this.viewDistance = value;
         return this;
      }

      private int totalTicks() {
         return this.explodeDelayTicks + this.outroTicks;
      }

      private DeathstormManager.Settings sanitize() {
         this.radius = Math.max(0.1, this.radius);
         this.explodeDelayTicks = Math.max(1, this.explodeDelayTicks);
         this.outroTicks = Math.max(1, this.outroTicks);
         this.projectileSpeed = Math.max(0.01F, this.projectileSpeed);
         this.viewDistance = Math.max(16.0, this.viewDistance);
         return this;
      }

      private DeathstormManager.Settings copy() {
         DeathstormManager.Settings s = new DeathstormManager.Settings();
         s.radius = this.radius;
         s.explodeDelayTicks = this.explodeDelayTicks;
         s.outroTicks = this.outroTicks;
         s.projectileSpeed = this.projectileSpeed;
         s.viewDistance = this.viewDistance;
         return s;
      }
   }
}
