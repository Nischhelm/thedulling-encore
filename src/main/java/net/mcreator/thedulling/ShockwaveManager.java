package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ShockwaveManager {
   private static final Map<ResourceLocation, Map<UUID, ShockwaveManager.ActiveShockwave>> ACTIVE_BY_DIM = new HashMap<>();
   private static final ResourceKey<DamageType> HERETIC_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "heretic_damage")
   );
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));

   public static UUID start(ServerLevel level, BlockPos origin) {
      return start(level, Vec3.atCenterOf(origin), new ShockwaveManager.Settings());
   }

   public static UUID start(ServerLevel level, Vec3 origin, ShockwaveManager.Settings settings) {
      ShockwaveManager.Settings sanitized = settings.sanitizedCopy();
      ShockwaveManager.ActiveShockwave wave = new ShockwaveManager.ActiveShockwave(UUID.randomUUID(), level.dimension().location(), origin, sanitized);
      ACTIVE_BY_DIM.computeIfAbsent(level.dimension().location(), k -> new LinkedHashMap<>()).put(wave.id, wave);
      ShockwavePackets.sendSpawn(level, wave);
      playEnergyCharge(level, origin);
      return wave.id;
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && event.getServer() != null) {
         for (ServerLevel level : event.getServer().getAllLevels()) {
            tickLevel(level);
         }
      }
   }

   private static void tickLevel(ServerLevel level) {
      Map<UUID, ShockwaveManager.ActiveShockwave> map = ACTIVE_BY_DIM.get(level.dimension().location());
      if (map != null && !map.isEmpty()) {
         Iterator<ShockwaveManager.ActiveShockwave> it = map.values().iterator();

         while (it.hasNext()) {
            ShockwaveManager.ActiveShockwave wave = it.next();
            if (wave.tick(level)) {
               it.remove();
            }
         }

         if (map.isEmpty()) {
            ACTIVE_BY_DIM.remove(level.dimension().location());
         }
      }
   }

   private static DamageSource hereticDamage(ServerLevel level) {
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(HERETIC_DAMAGE));
   }

   private static SoundEvent getSound(String name) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", name));
   }

   private static float randomPitch(ServerLevel level) {
      return 0.95F + level.random.nextFloat() * 0.1F;
   }

   private static void playEnergyCharge(ServerLevel level, Vec3 origin) {
      SoundEvent sound = getSound("energycharge");
      if (sound != null) {
         level.playSound(null, origin.x, origin.y, origin.z, sound, SoundSource.HOSTILE, 2.0F, randomPitch(level));
      }
   }

   private static void playEnergyBoom(ServerLevel level, Vec3 origin) {
      SoundEvent sound = getSound("energyboom");
      if (sound != null) {
         level.playSound(null, origin.x, origin.y, origin.z, sound, SoundSource.HOSTILE, 2.0F, randomPitch(level));
      }
   }

   public static class ActiveShockwave {
      public final UUID id;
      public final ResourceLocation dimensionId;
      public final Vec3 origin;
      public final ShockwaveManager.Settings settings;
      public int ageTicks;
      private boolean explosionPlayed;
      private final Set<Integer> hitEntityIds = new HashSet<>();

      public ActiveShockwave(UUID id, ResourceLocation dimensionId, Vec3 origin, ShockwaveManager.Settings settings) {
         this.id = id;
         this.dimensionId = dimensionId;
         this.origin = origin;
         this.settings = settings;
         this.ageTicks = 0;
         this.explosionPlayed = false;
      }

      public boolean tick(ServerLevel level) {
         int sphereTicks = ShockwaveMath.sphereStageTicks(this.settings);
         if (!this.explosionPlayed && this.ageTicks >= sphereTicks) {
            this.explosionPlayed = true;
            ShockwaveManager.playEnergyBoom(level, this.origin);
         }

         if (this.ageTicks >= sphereTicks && this.ageTicks < ShockwaveMath.totalLifetime(this.settings)) {
            this.tickTorusHits(level, this.ageTicks - sphereTicks);
         }

         this.ageTicks++;
         return this.ageTicks >= ShockwaveMath.totalLifetime(this.settings);
      }

      private void tickTorusHits(ServerLevel level, int torusAgeTicks) {
         float outerRadius = ShockwaveMath.currentTorusOuterRadius(this.settings, (float)torusAgeTicks);
         if (!(outerRadius <= 0.001F)) {
            float bounds = outerRadius + this.settings.ringThickness + 1.0F;
            AABB scanBox = new AABB(
               this.origin.x - (double)bounds,
               this.origin.y - (double)bounds,
               this.origin.z - (double)bounds,
               this.origin.x + (double)bounds,
               this.origin.y + (double)bounds,
               this.origin.z + (double)bounds
            );
            DamageSource source = ShockwaveManager.hereticDamage(level);

            for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, scanBox, this::canHitEntity)) {
               if (!this.hitEntityIds.contains(living.getId()) && this.intersectsEntityTorus(living, outerRadius)) {
                  this.hitEntityIds.add(living.getId());
                  living.hurt(source, this.settings.damage);
                  Vec3 away = new Vec3(living.getX() - this.origin.x, 0.0, living.getZ() - this.origin.z);
                  if (away.lengthSqr() < 1.0E-6) {
                     away = new Vec3(1.0, 0.0, 0.0);
                  }

                  away = away.normalize().scale((double)this.settings.horizontalKnockback);
                  living.setDeltaMovement(living.getDeltaMovement().add(away.x, (double)this.settings.verticalKnockback, away.z));
                  living.hurtMarked = true;
               }
            }
         }
      }

      private boolean canHitEntity(LivingEntity living) {
         return living.isAlive() && !living.isRemoved() && !living.getType().is(ShockwaveManager.DULL_TAG);
      }

      private boolean intersectsEntityTorus(LivingEntity living, float outerRadius) {
         AABB bb = living.getBoundingBox();
         double midX = (bb.minX + bb.maxX) * 0.5;
         double midY = (bb.minY + bb.maxY) * 0.5;
         double midZ = (bb.minZ + bb.maxZ) * 0.5;
         return this.sampleInside(midX, midY, midZ, outerRadius)
            || this.sampleInside(midX, bb.minY + 0.05, midZ, outerRadius)
            || this.sampleInside(midX, bb.maxY - 0.05, midZ, outerRadius)
            || this.sampleInside(bb.minX + 0.05, midY, midZ, outerRadius)
            || this.sampleInside(bb.maxX - 0.05, midY, midZ, outerRadius)
            || this.sampleInside(midX, midY, bb.minZ + 0.05, outerRadius)
            || this.sampleInside(midX, midY, bb.maxZ - 0.05, outerRadius);
      }

      private boolean sampleInside(double x, double y, double z, float outerRadius) {
         Vec3 relative = new Vec3(x - this.origin.x, y - this.origin.y, z - this.origin.z);
         return ShockwaveMath.isInsideTorus(relative, outerRadius, this.settings.ringThickness, this.settings.angleDeg, this.settings.rotationDeg);
      }
   }

   public static class Settings {
      public float sphereMaxRadius = 5.0F;
      public int sphereExpandTicks = 20;
      public int sphereImplodeTicks = 5;
      public float torusMaxRadius = 24.0F;
      public float ringThickness = 3.0F;
      public int torusExpandTicks = 80;
      public int torusFadeTicks = 10;
      public float damage = 20.0F;
      public float horizontalKnockback = 2.4F;
      public float verticalKnockback = 0.95F;
      public static final int DEFAULT_OUTER_COLOR = 3997520;
      public int outerColor = 3997520;
      public float angleDeg = 0.0F;
      public float rotationDeg = 0.0F;

      public ShockwaveManager.Settings sphereMaxRadius(float value) {
         this.sphereMaxRadius = value;
         return this;
      }

      public ShockwaveManager.Settings sphereExpandTicks(int value) {
         this.sphereExpandTicks = value;
         return this;
      }

      public ShockwaveManager.Settings sphereImplodeTicks(int value) {
         this.sphereImplodeTicks = value;
         return this;
      }

      public ShockwaveManager.Settings torusMaxRadius(float value) {
         this.torusMaxRadius = value;
         return this;
      }

      public ShockwaveManager.Settings ringThickness(float value) {
         this.ringThickness = value;
         return this;
      }

      public ShockwaveManager.Settings torusExpandTicks(int value) {
         this.torusExpandTicks = value;
         return this;
      }

      public ShockwaveManager.Settings torusFadeTicks(int value) {
         this.torusFadeTicks = value;
         return this;
      }

      public ShockwaveManager.Settings outerColor(int value) {
         this.outerColor = value;
         return this;
      }

      public ShockwaveManager.Settings damage(float value) {
         this.damage = value;
         return this;
      }

      public ShockwaveManager.Settings horizontalKnockback(float value) {
         this.horizontalKnockback = value;
         return this;
      }

      public ShockwaveManager.Settings verticalKnockback(float value) {
         this.verticalKnockback = value;
         return this;
      }

      public ShockwaveManager.Settings angleDeg(float value) {
         this.angleDeg = value;
         return this;
      }

      public ShockwaveManager.Settings rotationDeg(float value) {
         this.rotationDeg = value;
         return this;
      }

      public ShockwaveManager.Settings copy() {
         ShockwaveManager.Settings copy = new ShockwaveManager.Settings();
         copy.sphereMaxRadius = this.sphereMaxRadius;
         copy.sphereExpandTicks = this.sphereExpandTicks;
         copy.sphereImplodeTicks = this.sphereImplodeTicks;
         copy.torusMaxRadius = this.torusMaxRadius;
         copy.ringThickness = this.ringThickness;
         copy.torusExpandTicks = this.torusExpandTicks;
         copy.torusFadeTicks = this.torusFadeTicks;
         copy.damage = this.damage;
         copy.horizontalKnockback = this.horizontalKnockback;
         copy.verticalKnockback = this.verticalKnockback;
         copy.angleDeg = this.angleDeg;
         copy.rotationDeg = this.rotationDeg;
         copy.outerColor = this.outerColor;
         return copy;
      }

      public ShockwaveManager.Settings sanitizedCopy() {
         ShockwaveManager.Settings out = this.copy();
         out.sphereMaxRadius = Math.max(0.0F, out.sphereMaxRadius);
         out.sphereExpandTicks = Math.max(1, out.sphereExpandTicks);
         out.sphereImplodeTicks = Math.max(1, out.sphereImplodeTicks);
         out.torusMaxRadius = Math.max(0.0F, out.torusMaxRadius);
         out.ringThickness = Math.max(0.1F, out.ringThickness);
         out.torusExpandTicks = Math.max(1, out.torusExpandTicks);
         out.torusFadeTicks = Mth.clamp(out.torusFadeTicks, 0, out.torusExpandTicks);
         out.damage = Math.max(0.0F, out.damage);
         out.horizontalKnockback = Math.max(0.0F, out.horizontalKnockback);
         out.verticalKnockback = Math.max(0.0F, out.verticalKnockback);
         out.angleDeg = Mth.clamp(out.angleDeg, -180.0F, 180.0F);
         out.rotationDeg = ShockwaveMath.normalizeRotationDeg(out.rotationDeg);
         out.outerColor &= 16777215;
         return out;
      }
   }
}
