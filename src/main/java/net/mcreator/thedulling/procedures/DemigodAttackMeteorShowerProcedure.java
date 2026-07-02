package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.EnergyVortexAttack;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public class DemigodAttackMeteorShowerProcedure {
   private static final String K_ATTACK = "dg_attack";
   private static final String K_T = "dg_attack_t";
   private static final String K_NEXT_SPAWN_T = "dg_ms_next_t";
   private static final int DURATION_TICKS = 80;
   private static final int VORTEX_DURATION_TICKS = 600;
   private static final float VORTEX_HEIGHT = 30.0F;
   private static final float VORTEX_RADIUS = 6.0F;

   private static int rollIntervalTicks(RandomSource r) {
      return 5 + r.nextInt(7);
   }

   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity.level() instanceof ServerLevel level) {
            CompoundTag var7 = entity.getPersistentData();
            RandomSource rand = level.getRandom();
            int t = var7.getInt("dg_attack_t");
            if (t == 0) {
               var7.putInt("dg_ms_next_t", rollIntervalTicks(rand));
               spawnOpeningVortex(level, entity);
            }

            if (t >= 80) {
               var7.putInt("dg_attack", 0);
               var7.putInt("dg_attack_t", 0);
               var7.remove("dg_ms_next_t");
            } else {
               int nextSpawnAt = var7.getInt("dg_ms_next_t");
               if (nextSpawnAt <= 0) {
                  nextSpawnAt = rollIntervalTicks(rand);
                  var7.putInt("dg_ms_next_t", nextSpawnAt);
               }

               if (t >= nextSpawnAt) {
                  boolean spawned = trySpawnDullcubeMeteor(level, entity, rand);
                  var7.putInt("dg_ms_next_t", t + rollIntervalTicks(rand));
                  if (spawned) {
                     playFX(level, entity.blockPosition(), entity.getX(), entity.getY() + 1.0, entity.getZ());
                  }
               }
            }
         }
      }
   }

   private static void spawnOpeningVortex(ServerLevel level, Entity caster) {
      BlockPos ground = level.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(caster.getX(), caster.getY(), caster.getZ()));
      Vec3 vortexPos = new Vec3((double)ground.getX() + 0.5, (double)ground.getY(), (double)ground.getZ() + 0.5);
      EnergyVortexAttack.spawn(level, vortexPos, caster instanceof LivingEntity living ? living : null, 600, 30.0F, 6.0F);
   }

   private static boolean trySpawnDullcubeMeteor(ServerLevel level, Entity caster, RandomSource rand) {
      EntityType<? extends Mob> type;
      try {
         type = (EntityType<? extends Mob>)ThedullingModEntities.DULLCUBE.get();
      } catch (Throwable var28) {
         return false;
      }

      if (type == null) {
         return false;
      } else {
         int minY = level.getMinBuildHeight();
         int maxY = level.getMaxBuildHeight() - 2;

         for (int tries = 0; tries < 18; tries++) {
            double rMin = 8.0;
            double rMax = 64.0;
            double r2 = rMin * rMin + rand.nextDouble() * (rMax * rMax - rMin * rMin);
            double r = Math.sqrt(r2);
            double ang = rand.nextDouble() * (Math.PI * 2);
            double ox = Math.cos(ang) * r;
            double oz = Math.sin(ang) * r;
            int bx = Mth.floor(caster.getX() + ox);
            int bz = Mth.floor(caster.getZ() + oz);
            int by = Mth.floor(caster.getY()) + 24 + rand.nextInt(33);
            by = Mth.clamp(by, minY + 16, maxY);
            BlockPos top = new BlockPos(bx, by, bz);
            if (level.hasChunkAt(top) && level.getBlockState(top).isAir()) {
               boolean clear = true;

               for (int i = 0; i < 16; i++) {
                  BlockPos p = top.below(i);
                  if (p.getY() < minY) {
                     clear = false;
                     break;
                  }

                  if (!level.hasChunkAt(p)) {
                     clear = false;
                     break;
                  }

                  if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
                     clear = false;
                     break;
                  }
               }

               if (clear) {
                  Mob mob = (Mob)type.create(level);
                  if (mob == null) {
                     return false;
                  }

                  mob.moveTo((double)top.getX() + 0.5, (double)top.getY() + 0.5, (double)top.getZ() + 0.5, rand.nextFloat() * 360.0F, 0.0F);
                  if (level.noCollision(mob)) {
                     mob.finalizeSpawn(level, level.getCurrentDifficultyAt(top), MobSpawnType.EVENT, null, null);
                     level.addFreshEntity(mob);
                     playFX(level, top, (double)top.getX() + 0.5, (double)top.getY() + 0.5, (double)top.getZ() + 0.5);
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   private static void playFX(ServerLevel level, BlockPos soundPos, double x, double y, double z) {
      level.playSound(null, soundPos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 5.0F, 0.5F);
      level.sendParticles(ParticleTypes.SQUID_INK, x, y, z, 24, 0.45, 0.45, 0.45, 0.06);
      ParticleType<?> pt = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "eye"));
      if (pt instanceof SimpleParticleType eye) {
         level.sendParticles(eye, x, y, z, 18, 0.35, 0.35, 0.35, 0.05);
      }
   }
}
