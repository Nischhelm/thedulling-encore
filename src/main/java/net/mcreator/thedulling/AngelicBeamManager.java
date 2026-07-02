package net.mcreator.thedulling;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public final class AngelicBeamManager {
   public static final int INTRO_TICKS = 5;
   public static final int OUTRO_TICKS = 5;
   public static final int DAMAGE_INTERVAL_TICKS = 5;
   public static final float DAMAGE_PER_PULSE = 5.0F;
   public static final float DEFAULT_RADIUS = 2.5F;
   private static final ResourceKey<DamageType> ANGELIC_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "angelic_damage")
   );
   private static final TagKey<EntityType<?>> DULL_ENTITY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "angelimmune"));
   private static final Map<ResourceKey<Level>, LinkedHashMap<UUID, AngelicBeamManager.ActiveBeam>> ACTIVE_BEAMS = new HashMap<>();

   private AngelicBeamManager() {
   }

   public static void trigger(ServerLevel level, BlockPos pos, int holdTicks) {
      trigger(level, (double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, holdTicks, 2.5F);
   }

   public static void trigger(ServerLevel level, BlockPos pos, int holdTicks, float radius) {
      trigger(level, (double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, holdTicks, radius);
   }

   public static void trigger(ServerLevel level, Vec3 pos, int holdTicks) {
      trigger(level, pos.x, pos.y, pos.z, holdTicks, 2.5F);
   }

   public static void trigger(ServerLevel level, Vec3 pos, int holdTicks, float radius) {
      trigger(level, pos.x, pos.y, pos.z, holdTicks, radius);
   }

   public static void trigger(ServerLevel level, double x, double y, double z, int holdTicks, float radius) {
      holdTicks = Math.max(1, holdTicks);
      radius = Math.max(0.05F, radius);
      AngelicBeamManager.ActiveBeam beam = new AngelicBeamManager.ActiveBeam(UUID.randomUUID(), level.dimension(), x, y, z, holdTicks, radius, 0);
      ACTIVE_BEAMS.computeIfAbsent(level.dimension(), k -> new LinkedHashMap<>()).put(beam.id, beam);
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "angelic_beam"));
      if (sound != null) {
         float pitch = 0.95F + level.random.nextFloat() * 0.1F;
         level.playSound(null, BlockPos.containing(x, y, z), sound, SoundSource.HOSTILE, 2.0F, pitch);
      }

      AngelicBeamPackets.sendSpawn(level, beam);
   }

   public static void tick(ServerLevel level) {
      LinkedHashMap<UUID, AngelicBeamManager.ActiveBeam> beams = ACTIVE_BEAMS.get(level.dimension());
      if (beams != null && !beams.isEmpty()) {
         Iterator<AngelicBeamManager.ActiveBeam> it = beams.values().iterator();

         while (it.hasNext()) {
            AngelicBeamManager.ActiveBeam beam = it.next();
            beam.ageTicks++;
            if (beam.isDamageTick()) {
               damageEntitiesInBeam(level, beam);
            }

            if (beam.ageTicks >= beam.totalLifetime()) {
               AngelicBeamPackets.sendRemove(level, beam.id);
               it.remove();
            }
         }

         if (beams.isEmpty()) {
            ACTIVE_BEAMS.remove(level.dimension());
         }
      }
   }

   private static void damageEntitiesInBeam(ServerLevel level, AngelicBeamManager.ActiveBeam beam) {
      double r = (double)beam.radius;
      double rSqr = r * r;
      AABB hitbox = new AABB(beam.x - r, (double)level.getMinBuildHeight(), beam.z - r, beam.x + r, (double)level.getMaxBuildHeight(), beam.z + r);
      DamageSource source = angelicDamage(level);

      for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, hitbox, e -> e.isAlive() && !e.isRemoved())) {
         if (!target.getType().is(DULL_ENTITY_TAG)) {
            double dx = target.getX() - beam.x;
            double dz = target.getZ() - beam.z;
            if (dx * dx + dz * dz <= rSqr) {
               target.hurt(source, 5.0F);
            }
         }
      }
   }

   private static DamageSource angelicDamage(ServerLevel level) {
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ANGELIC_DAMAGE));
   }

   public static void syncToPlayer(ServerPlayer player) {
      LinkedHashMap<UUID, AngelicBeamManager.ActiveBeam> beams = ACTIVE_BEAMS.get(player.serverLevel().dimension());
      if (beams != null && !beams.isEmpty()) {
         for (AngelicBeamManager.ActiveBeam beam : beams.values()) {
            AngelicBeamPackets.sendSpawn(player, beam);
         }
      }
   }

   public static void clearAll() {
      ACTIVE_BEAMS.clear();
   }

   public static Collection<AngelicBeamManager.ActiveBeam> getActiveBeams(ServerLevel level) {
      LinkedHashMap<UUID, AngelicBeamManager.ActiveBeam> beams = ACTIVE_BEAMS.get(level.dimension());
      return (Collection<AngelicBeamManager.ActiveBeam>)(beams == null ? Collections.emptyList() : Collections.unmodifiableCollection(beams.values()));
   }

   public static final class ActiveBeam {
      public final UUID id;
      public final ResourceKey<Level> dimension;
      public final double x;
      public final double y;
      public final double z;
      public final int holdTicks;
      public final float radius;
      public int ageTicks;

      public ActiveBeam(UUID id, ResourceKey<Level> dimension, double x, double y, double z, int holdTicks, float radius, int ageTicks) {
         this.id = id;
         this.dimension = dimension;
         this.x = x;
         this.y = y;
         this.z = z;
         this.holdTicks = holdTicks;
         this.radius = radius;
         this.ageTicks = ageTicks;
      }

      public int totalLifetime() {
         return 5 + this.holdTicks + 5;
      }

      public boolean isDamageTick() {
         return this.ageTicks >= 5 && this.ageTicks < 5 + this.holdTicks && (this.ageTicks - 5) % 5 == 0;
      }
   }
}
