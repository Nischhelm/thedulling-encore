package net.mcreator.thedulling.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.entity.DarkEnergyProjectileEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.network.DarkEnergyAttackPackets;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DarkEnergyAttackManager {
   private static final Map<ResourceKey<Level>, List<DarkEnergyAttackManager.OrbInstance>> ACTIVE = new HashMap<>();
   public static final Vec3 DEFAULT_DOWN = new Vec3(0.0, -1.0, 0.0);
   public static final Vec3 WORLD_UP = new Vec3(0.0, 1.0, 0.0);
   public static final Vec3 WORLD_X = new Vec3(1.0, 0.0, 0.0);
   private static final ResourceLocation ENERGY_CHARGE_SOUND_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "energycharge");
   private static final ResourceLocation LASER_PEW_SOUND_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "laserpew");

   public static DarkEnergyAttackManager.OrbInstance start(ServerLevel level, Vec3 initialOrigin, DarkEnergyAttackManager.Settings settings) {
      DarkEnergyAttackManager.Settings built = settings == null ? new DarkEnergyAttackManager.Settings() : settings;
      DarkEnergyAttackManager.OrbInstance orb = new DarkEnergyAttackManager.OrbInstance(initialOrigin, built);
      listFor(level).add(orb);
      playSound(level, orb.lastOrigin, ENERGY_CHARGE_SOUND_ID, SoundSource.HOSTILE, 2.0F, 0.94F + level.random.nextFloat() * 0.12F);
      syncOrb(level, orb);
      return orb;
   }

   public static List<DarkEnergyAttackManager.OrbInstance> getActiveOrbs(ServerLevel level) {
      List<DarkEnergyAttackManager.OrbInstance> list = ACTIVE.get(level.dimension());
      return list == null ? Collections.emptyList() : Collections.unmodifiableList(list);
   }

   public static void clear(ServerLevel level) {
      List<DarkEnergyAttackManager.OrbInstance> list = ACTIVE.get(level.dimension());
      if (list != null) {
         for (DarkEnergyAttackManager.OrbInstance orb : list) {
            removeOrb(level, orb);
         }

         list.clear();
      }
   }

   public static Vec3 playerEyeOrigin(ServerPlayer player) {
      return player.getEyePosition();
   }

   public static DarkEnergyAttackManager.OriginController fixedOrigin(Vec3 origin) {
      Vec3 frozen = origin == null ? Vec3.ZERO : origin;
      return (level, orb) -> frozen;
   }

   public static DarkEnergyAttackManager.OriginController followEntity(Entity entity, Vec3 offset) {
      Vec3 localOffset = offset == null ? Vec3.ZERO : offset;
      return (level, orb) -> entity != null && entity.isAlive() && entity.level() == level ? entity.position().add(localOffset) : orb.lastOrigin;
   }

   public static DarkEnergyAttackManager.OriginController followPlayerEyes(ServerPlayer player) {
      return (level, orb) -> player != null && player.isAlive() && player.level() == level ? playerEyeOrigin(player) : orb.lastOrigin;
   }

   public static DarkEnergyAttackManager.TargetController fixedPoint(Vec3 point) {
      Vec3 frozen = point == null ? Vec3.ZERO : point;
      return (level, orb) -> frozen;
   }

   public static DarkEnergyAttackManager.TargetController pointSupplier(Supplier<Vec3> pointSupplier) {
      return (level, orb) -> {
         if (pointSupplier == null) {
            return orb.lastKnownTargetPos;
         } else {
            Vec3 point = pointSupplier.get();
            return point == null ? orb.lastKnownTargetPos : point;
         }
      };
   }

   public static DarkEnergyAttackManager.TargetController trackEntity(Entity entity) {
      return (level, orb) -> entity != null && entity.isAlive() && entity.level() == level ? entity.getBoundingBox().getCenter() : orb.lastKnownTargetPos;
   }

   public static DarkEnergyAttackManager.TargetController trackPlayerCrosshair(ServerPlayer player, double range) {
      double maxRange = Math.max(1.0, range);
      return (level, orb) -> {
         if (player != null && player.isAlive() && player.level() == level) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getViewVector(1.0F);
            Vec3 end = eye.add(look.scale(maxRange));
            BlockHitResult blockHit = level.clip(new ClipContext(eye, end, Block.OUTLINE, Fluid.NONE, player));
            double blockDistSqr = blockHit.getType() == Type.MISS ? Double.MAX_VALUE : eye.distanceToSqr(blockHit.getLocation());
            AABB scanBox = player.getBoundingBox().expandTowards(look.scale(maxRange)).inflate(1.5);
            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
               player, eye, end, scanBox, e -> e != null && e.isAlive() && e.isPickable() && e != player, maxRange * maxRange
            );
            double entityDistSqr = entityHit == null ? Double.MAX_VALUE : eye.distanceToSqr(entityHit.getLocation());
            if (entityHit != null && entityDistSqr <= blockDistSqr) {
               return entityHit.getEntity().getBoundingBox().getCenter();
            } else {
               return blockHit.getType() != Type.MISS ? blockHit.getLocation() : end;
            }
         } else {
            return orb.lastKnownTargetPos;
         }
      };
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            List<DarkEnergyAttackManager.OrbInstance> list = ACTIVE.get(level.dimension());
            if (list != null && !list.isEmpty()) {
               Iterator<DarkEnergyAttackManager.OrbInstance> it = list.iterator();

               while (it.hasNext()) {
                  DarkEnergyAttackManager.OrbInstance orb = it.next();
                  if (orb != null && !orb.removed) {
                     orb.tick(level);
                     if (orb.removed) {
                        removeOrb(level, orb);
                        it.remove();
                     } else {
                        syncOrb(level, orb);
                     }
                  } else {
                     if (orb != null) {
                        removeOrb(level, orb);
                     }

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

   private static List<DarkEnergyAttackManager.OrbInstance> listFor(ServerLevel level) {
      return ACTIVE.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
   }

   private static void syncOrb(ServerLevel level, DarkEnergyAttackManager.OrbInstance orb) {
      DarkEnergyAttackPackets.SyncMessage msg = DarkEnergyAttackPackets.SyncMessage.from(level, orb);

      for (ServerPlayer player : level.players()) {
         DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
      }
   }

   private static void removeOrb(ServerLevel level, DarkEnergyAttackManager.OrbInstance orb) {
      DarkEnergyAttackPackets.RemoveMessage msg = new DarkEnergyAttackPackets.RemoveMessage(orb.id);

      for (ServerPlayer player : level.players()) {
         DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
      }
   }

   private static void playSound(ServerLevel level, Vec3 pos, ResourceLocation soundId, SoundSource source, float volume, float pitch) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(soundId);
      if (sound != null) {
         level.playSound(null, pos.x, pos.y, pos.z, sound, source, volume, pitch);
      }
   }

   public static Vec3 normalizeOr(Vec3 v, Vec3 fallback) {
      return v != null && !(v.lengthSqr() < 1.0E-8) ? v.normalize() : fallback;
   }

   public static Vec3 safePerpendicular(Vec3 v) {
      Vec3 n = normalizeOr(v, DEFAULT_DOWN);
      Vec3 ref = Math.abs(n.y) < 0.98 ? WORLD_UP : WORLD_X;
      Vec3 axis = n.cross(ref);
      if (axis.lengthSqr() < 1.0E-8) {
         axis = n.cross(WORLD_X);
      }

      return normalizeOr(axis, WORLD_X);
   }

   public static class OrbInstance {
      public final UUID id = UUID.randomUUID();
      public final Entity owner;
      public final int introTicks;
      public final int firingTicks;
      public final int outroTicks;
      public final int projectileCount;
      public final int projectileIntervalTicks;
      public final double sphereRadius;
      public final double projectileSpeed;
      public final DarkEnergyAttackManager.OriginController originController;
      public final DarkEnergyAttackManager.TargetController targetController;
      public final int totalTicks;
      public int ticksLived = 0;
      public boolean removed = false;
      public Vec3 lastOrigin;
      public Vec3 lastKnownTargetPos;

      private OrbInstance(Vec3 initialOrigin, DarkEnergyAttackManager.Settings settings) {
         this.owner = settings.owner;
         this.introTicks = settings.introTicks;
         this.firingTicks = settings.firingTicks;
         this.outroTicks = settings.outroTicks;
         this.projectileCount = settings.projectileCount;
         this.projectileIntervalTicks = settings.projectileIntervalTicks;
         this.sphereRadius = settings.sphereRadius;
         this.projectileSpeed = settings.projectileSpeed;
         this.originController = settings.originController == null ? DarkEnergyAttackManager.fixedOrigin(initialOrigin) : settings.originController;
         this.targetController = settings.targetController;
         this.totalTicks = this.introTicks + this.firingTicks + this.outroTicks;
         this.lastOrigin = initialOrigin == null ? Vec3.ZERO : initialOrigin;
         this.lastKnownTargetPos = this.lastOrigin.add(DarkEnergyAttackManager.DEFAULT_DOWN.scale(16.0));
      }

      public float getRenderAlpha() {
         if (this.ticksLived < this.introTicks) {
            return this.introTicks <= 0 ? 1.0F : Mth.clamp((float)(this.ticksLived + 1) / (float)this.introTicks, 0.0F, 1.0F);
         } else {
            int outroStart = this.introTicks + this.firingTicks;
            if (this.ticksLived >= outroStart) {
               if (this.outroTicks <= 0) {
                  return 0.0F;
               } else {
                  float t = (float)(this.ticksLived - outroStart + 1) / (float)this.outroTicks;
                  return Mth.clamp(1.0F - t, 0.0F, 1.0F);
               }
            } else {
               return 1.0F;
            }
         }
      }

      private void tick(ServerLevel level) {
         Vec3 newOrigin = this.originController.getOrigin(level, this);
         if (newOrigin != null) {
            this.lastOrigin = newOrigin;
         }

         Vec3 newTarget = this.targetController.getTargetPos(level, this);
         if (newTarget != null) {
            this.lastKnownTargetPos = newTarget;
         }

         if (this.shouldFireNow()) {
            this.fireProjectile(level);
         }

         this.ticksLived++;
         if (this.ticksLived >= this.totalTicks) {
            this.removed = true;
         }
      }

      private boolean shouldFireNow() {
         if (this.projectileCount <= 0) {
            return false;
         } else if (this.ticksLived >= this.introTicks && this.ticksLived < this.introTicks + this.firingTicks) {
            int local = this.ticksLived - this.introTicks;
            if (local % this.projectileIntervalTicks != 0) {
               return false;
            } else {
               int shotIndex = local / this.projectileIntervalTicks;
               return shotIndex < this.projectileCount;
            }
         } else {
            return false;
         }
      }

      private void fireProjectile(ServerLevel level) {
         Vec3 target = this.lastKnownTargetPos == null ? this.lastOrigin.add(DarkEnergyAttackManager.DEFAULT_DOWN.scale(16.0)) : this.lastKnownTargetPos;
         Vec3 direction = DarkEnergyAttackManager.normalizeOr(target.subtract(this.lastOrigin), DarkEnergyAttackManager.DEFAULT_DOWN);
         DarkEnergyProjectileEntity projectile = new DarkEnergyProjectileEntity(
            (EntityType<? extends DarkEnergyProjectileEntity>)ThedullingModEntities.DARK_ENERGY_PROJECTILE.get(), level
         );
         projectile.setPos(this.lastOrigin.x, this.lastOrigin.y, this.lastOrigin.z);
         projectile.setOwner(this.owner instanceof LivingEntity living ? living : null);
         projectile.shoot(direction.x, direction.y, direction.z, (float)this.projectileSpeed, 0.0F);
         level.addFreshEntity(projectile);
         DarkEnergyAttackManager.playSound(
            level, this.lastOrigin, DarkEnergyAttackManager.LASER_PEW_SOUND_ID, SoundSource.HOSTILE, 1.8F, 0.96F + level.random.nextFloat() * 0.08F
         );
      }
   }

   @FunctionalInterface
   public interface OriginController {
      Vec3 getOrigin(ServerLevel var1, DarkEnergyAttackManager.OrbInstance var2);
   }

   public static class Settings {
      private Entity owner = null;
      private int introTicks = 10;
      private int firingTicks = 15;
      private int outroTicks = 10;
      private int projectileCount = 3;
      private int projectileIntervalTicks = 5;
      private double sphereRadius = 1.5;
      private double projectileSpeed = 1.0;
      private DarkEnergyAttackManager.OriginController originController = null;
      private DarkEnergyAttackManager.TargetController targetController = DarkEnergyAttackManager.fixedPoint(Vec3.ZERO);

      public DarkEnergyAttackManager.Settings owner(Entity owner) {
         this.owner = owner;
         return this;
      }

      public DarkEnergyAttackManager.Settings introTicks(int introTicks) {
         this.introTicks = Math.max(0, introTicks);
         return this;
      }

      public DarkEnergyAttackManager.Settings firingTicks(int firingTicks) {
         this.firingTicks = Math.max(0, firingTicks);
         return this;
      }

      public DarkEnergyAttackManager.Settings outroTicks(int outroTicks) {
         this.outroTicks = Math.max(0, outroTicks);
         return this;
      }

      public DarkEnergyAttackManager.Settings projectileCount(int projectileCount) {
         this.projectileCount = Math.max(0, projectileCount);
         return this;
      }

      public DarkEnergyAttackManager.Settings projectileIntervalTicks(int projectileIntervalTicks) {
         this.projectileIntervalTicks = Math.max(1, projectileIntervalTicks);
         return this;
      }

      public DarkEnergyAttackManager.Settings sphereRadius(double sphereRadius) {
         this.sphereRadius = Math.max(0.1, sphereRadius);
         return this;
      }

      public DarkEnergyAttackManager.Settings projectileSpeed(double projectileSpeed) {
         this.projectileSpeed = Math.max(0.05, projectileSpeed);
         return this;
      }

      public DarkEnergyAttackManager.Settings originController(DarkEnergyAttackManager.OriginController originController) {
         this.originController = originController;
         return this;
      }

      public DarkEnergyAttackManager.Settings targetController(DarkEnergyAttackManager.TargetController targetController) {
         if (targetController != null) {
            this.targetController = targetController;
         }

         return this;
      }
   }

   @FunctionalInterface
   public interface TargetController {
      Vec3 getTargetPos(ServerLevel var1, DarkEnergyAttackManager.OrbInstance var2);
   }
}
