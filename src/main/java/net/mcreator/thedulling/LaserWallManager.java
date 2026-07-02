package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.network.SpawnLaserWallS2CPacket;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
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
public class LaserWallManager {
   private static final Map<ResourceKey<Level>, List<LaserWallManager.ActiveWall>> ACTIVE = new HashMap<>();
   private static final ResourceLocation ANGELIC_DAMAGE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "angelic_damage");
   private static final TagKey<EntityType<?>> ANGEL_IMMUNE_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "angelimmune"));

   public static void start(ServerLevel level, Vec3 origin, LaserWallManager.Settings settings) {
      if (level != null && origin != null && settings != null) {
         LaserWallManager.Settings s = settings.copy().sanitize();
         LaserWallManager.ActiveWall wall = new LaserWallManager.ActiveWall(origin, s.forward, new Vec3(-s.forward.z, 0.0, s.forward.x), s);
         ACTIVE.computeIfAbsent(level.dimension(), k -> new ArrayList<>()).add(wall);
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "laserwall"));
         if (sound != null) {
            level.playSound(null, origin.x, origin.y, origin.z, sound, SoundSource.HOSTILE, 1.5F, 0.95F + level.random.nextFloat() * 0.1F);
         }

         DullingNetwork.CHANNEL
            .send(
               PacketDistributor.NEAR.with(() -> new TargetPoint(origin.x, origin.y, origin.z, s.viewDistance, level.dimension())),
               new SpawnLaserWallS2CPacket(
                  origin.x,
                  origin.y,
                  origin.z,
                  s.forward.x,
                  s.forward.z,
                  s.count,
                  s.spacing,
                  s.speedPerTick,
                  s.lifetimeTicks,
                  s.fadeInTicks,
                  s.riseTicks,
                  s.beamExtendTicks,
                  s.fadeOutTicks,
                  s.riseHeight,
                  s.beamLength,
                  s.sphereRadius,
                  s.beamRadius
               )
            );
      }
   }

   @SubscribeEvent
   public static void onServerTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            List<LaserWallManager.ActiveWall> list = ACTIVE.get(level.dimension());
            if (list != null && !list.isEmpty()) {
               Iterator<LaserWallManager.ActiveWall> it = list.iterator();

               while (it.hasNext()) {
                  LaserWallManager.ActiveWall wall = it.next();
                  wall.age++;
                  if (wall.age % wall.settings.hitIntervalTicks == 0) {
                     damageWall(level, wall);
                  }

                  if (wall.age >= wall.settings.lifetimeTicks) {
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

   private static void damageWall(ServerLevel level, LaserWallManager.ActiveWall wall) {
      double rise = getRiseAmount(wall);
      double beamLength = getBeamLength(wall);
      if (!(beamLength <= 0.001)) {
         double forwardDistance = getForwardDistance(wall);
         double halfCount = (double)(wall.settings.count - 1) * 0.5;

         for (int i = 0; i < wall.settings.count; i++) {
            double lateral = ((double)i - halfCount) * wall.settings.spacing;
            Vec3 spherePos = wall.origin.add(wall.right.scale(lateral)).add(wall.forward.scale(forwardDistance)).add(0.0, rise, 0.0);
            double r = wall.settings.damageRadius;
            AABB box = new AABB(spherePos.x - r, spherePos.y - beamLength, spherePos.z - r, spherePos.x + r, spherePos.y, spherePos.z + r);

            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, entity -> {
               if (!entity.isAlive()) {
                  return false;
               } else {
                  return wall.settings.owner != null && entity.getUUID().equals(wall.settings.owner) ? false : !entity.getType().is(ANGEL_IMMUNE_TAG);
               }
            })) {
               target.hurt(makeAngelicDamage(level, wall.settings.ownerEntity(level)), wall.settings.damage);
            }
         }
      }
   }

   private static DamageSource makeAngelicDamage(ServerLevel level, Entity directEntity) {
      Reference<DamageType> holder = level.registryAccess()
         .registryOrThrow(Registries.DAMAGE_TYPE)
         .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, ANGELIC_DAMAGE_ID));
      return directEntity != null ? new DamageSource(holder, directEntity) : new DamageSource(holder);
   }

   private static double getRiseAmount(LaserWallManager.ActiveWall wall) {
      int t = wall.age;
      int start = wall.settings.fadeInTicks;
      int end = start + wall.settings.riseTicks;
      if (t <= start) {
         return 0.0;
      } else if (t >= end) {
         return wall.settings.riseHeight;
      } else {
         double p = (double)(t - start) / (double)wall.settings.riseTicks;
         p = easeOutCubic(p);
         return wall.settings.riseHeight * p;
      }
   }

   private static double getBeamLength(LaserWallManager.ActiveWall wall) {
      int t = wall.age;
      int start = wall.settings.fadeInTicks + wall.settings.riseTicks;
      int end = start + wall.settings.beamExtendTicks;
      if (t <= start) {
         return 0.0;
      } else if (t >= end) {
         return wall.settings.beamLength;
      } else {
         double p = (double)(t - start) / (double)wall.settings.beamExtendTicks;
         p = easeOutCubic(p);
         return wall.settings.beamLength * p;
      }
   }

   private static double getForwardDistance(LaserWallManager.ActiveWall wall) {
      int t = wall.age;
      int moveStart = wall.settings.fadeInTicks + wall.settings.riseTicks + wall.settings.beamExtendTicks;
      return t <= moveStart ? 0.0 : (double)(t - moveStart) * wall.settings.speedPerTick;
   }

   private static double easeOutCubic(double x) {
      double inv = 1.0 - x;
      return 1.0 - inv * inv * inv;
   }

   private static class ActiveWall {
      private final Vec3 origin;
      private final Vec3 forward;
      private final Vec3 right;
      private final LaserWallManager.Settings settings;
      private int age = 0;

      private ActiveWall(Vec3 origin, Vec3 forward, Vec3 right, LaserWallManager.Settings settings) {
         this.origin = origin;
         this.forward = forward;
         this.right = right;
         this.settings = settings;
      }
   }

   public static class Settings {
      private Vec3 forward = new Vec3(0.0, 0.0, 1.0);
      private int count = 1;
      private double spacing = 1.5;
      private double speedPerTick = 0.4;
      private int lifetimeTicks = 70;
      private int fadeInTicks = 5;
      private int riseTicks = 10;
      private int beamExtendTicks = 5;
      private int fadeOutTicks = 5;
      private double riseHeight = 3.0;
      private double beamLength = 5.0;
      private double sphereRadius = 0.65;
      private double beamRadius = 0.23;
      private double damageRadius = 0.4;
      private float damage = 4.0F;
      private int hitIntervalTicks = 2;
      private double viewDistance = 160.0;
      private UUID owner = null;

      public LaserWallManager.Settings forward(Vec3 forward) {
         this.forward = forward;
         return this;
      }

      public LaserWallManager.Settings count(int count) {
         this.count = count;
         return this;
      }

      public LaserWallManager.Settings spacing(double spacing) {
         this.spacing = spacing;
         return this;
      }

      public LaserWallManager.Settings speedPerTick(double speedPerTick) {
         this.speedPerTick = speedPerTick;
         return this;
      }

      public LaserWallManager.Settings lifetimeTicks(int lifetimeTicks) {
         this.lifetimeTicks = lifetimeTicks;
         return this;
      }

      public LaserWallManager.Settings fadeInTicks(int fadeInTicks) {
         this.fadeInTicks = fadeInTicks;
         return this;
      }

      public LaserWallManager.Settings riseTicks(int riseTicks) {
         this.riseTicks = riseTicks;
         return this;
      }

      public LaserWallManager.Settings beamExtendTicks(int beamExtendTicks) {
         this.beamExtendTicks = beamExtendTicks;
         return this;
      }

      public LaserWallManager.Settings fadeOutTicks(int fadeOutTicks) {
         this.fadeOutTicks = fadeOutTicks;
         return this;
      }

      public LaserWallManager.Settings riseHeight(double riseHeight) {
         this.riseHeight = riseHeight;
         return this;
      }

      public LaserWallManager.Settings beamLength(double beamLength) {
         this.beamLength = beamLength;
         return this;
      }

      public LaserWallManager.Settings sphereRadius(double sphereRadius) {
         this.sphereRadius = sphereRadius;
         return this;
      }

      public LaserWallManager.Settings beamRadius(double beamRadius) {
         this.beamRadius = beamRadius;
         return this;
      }

      public LaserWallManager.Settings damageRadius(double damageRadius) {
         this.damageRadius = damageRadius;
         return this;
      }

      public LaserWallManager.Settings damage(float damage) {
         this.damage = damage;
         return this;
      }

      public LaserWallManager.Settings hitIntervalTicks(int hitIntervalTicks) {
         this.hitIntervalTicks = hitIntervalTicks;
         return this;
      }

      public LaserWallManager.Settings owner(Entity owner) {
         this.owner = owner != null ? owner.getUUID() : null;
         return this;
      }

      public LaserWallManager.Settings viewDistance(double viewDistance) {
         this.viewDistance = viewDistance;
         return this;
      }

      private LaserWallManager.Settings sanitize() {
         Vec3 flat = new Vec3(this.forward.x, 0.0, this.forward.z);
         if (flat.lengthSqr() < 1.0E-6) {
            flat = new Vec3(0.0, 0.0, 1.0);
         }

         this.forward = flat.normalize();
         this.count = Math.max(1, this.count);
         this.spacing = Math.max(0.0, this.spacing);
         this.speedPerTick = Math.max(0.0, this.speedPerTick);
         this.fadeInTicks = Math.max(1, this.fadeInTicks);
         this.riseTicks = Math.max(1, this.riseTicks);
         this.beamExtendTicks = Math.max(1, this.beamExtendTicks);
         this.fadeOutTicks = Math.max(1, this.fadeOutTicks);
         this.lifetimeTicks = Math.max(this.fadeInTicks + this.riseTicks + this.beamExtendTicks + this.fadeOutTicks + 1, this.lifetimeTicks);
         this.riseHeight = Math.max(0.0, this.riseHeight);
         this.beamLength = Math.max(0.0, this.beamLength);
         this.sphereRadius = Math.max(0.05, this.sphereRadius);
         this.beamRadius = Math.max(0.03, this.beamRadius);
         this.damageRadius = Math.max(this.beamRadius, this.damageRadius);
         this.hitIntervalTicks = Math.max(1, this.hitIntervalTicks);
         this.viewDistance = Math.max(16.0, this.viewDistance);
         return this;
      }

      private LaserWallManager.Settings copy() {
         LaserWallManager.Settings s = new LaserWallManager.Settings();
         s.forward = this.forward;
         s.count = this.count;
         s.spacing = this.spacing;
         s.speedPerTick = this.speedPerTick;
         s.lifetimeTicks = this.lifetimeTicks;
         s.fadeInTicks = this.fadeInTicks;
         s.riseTicks = this.riseTicks;
         s.beamExtendTicks = this.beamExtendTicks;
         s.fadeOutTicks = this.fadeOutTicks;
         s.riseHeight = this.riseHeight;
         s.beamLength = this.beamLength;
         s.sphereRadius = this.sphereRadius;
         s.beamRadius = this.beamRadius;
         s.damageRadius = this.damageRadius;
         s.damage = this.damage;
         s.hitIntervalTicks = this.hitIntervalTicks;
         s.viewDistance = this.viewDistance;
         s.owner = this.owner;
         return s;
      }

      private Entity ownerEntity(ServerLevel level) {
         return this.owner == null ? null : level.getEntity(this.owner);
      }
   }
}
