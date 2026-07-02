package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import net.mcreator.thedulling.entity.ArcaneEnergyEntity;
import net.mcreator.thedulling.entity.DevastatorEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.procedures.DevastatorJumpProcedure;
import net.mcreator.thedulling.procedures.DevastatorSpitProcedure;
import net.mcreator.thedulling.world.VanityWaveManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.registries.ForgeRegistries;

public final class DevastatorAttackManager {
   private static final String INTRO_DONE_TAG = "thedulling_devastator_intro_done";
   private static final String ATK_ACTIVE = "thedulling_dev_attack_active";
   private static final String ATK_TYPE = "thedulling_dev_attack_type";
   private static final String ATK_AGE = "thedulling_dev_attack_age";
   private static final String LAST_ATK = "thedulling_dev_last_attack";
   private static final String A1_TX = "thedulling_dev_a1_tx";
   private static final String A1_TZ = "thedulling_dev_a1_tz";
   private static final String A1_STAGE = "thedulling_dev_a1_stage";
   private static final String A1_WAS_AIR = "thedulling_dev_a1_was_air";
   private static final String A6_DX = "thedulling_dev_a6_dx";
   private static final String A6_DZ = "thedulling_dev_a6_dz";
   private static final String A6_WAS_AIR = "thedulling_dev_a6_was_air";
   private static final String A7_SPAWNED = "thedulling_dev_a7_spawned";
   private static final ResourceLocation EYE_PARTICLE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "eye");
   private static final int COOLDOWN_MIN = 20;
   private static final int COOLDOWN_MAX = 30;
   private static final double MAX_SPECIAL_ATTACK_DISTANCE = 16.0;
   private static final double MAX_SPECIAL_ATTACK_DISTANCE_SQR = 256.0;
   private static final double SHOCKWAVE_START_RANGE = 8.0;
   private static final double SHOCKWAVE_START_RANGE_SQR = 64.0;
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));

   private DevastatorAttackManager() {
   }

   public static void tick(DevastatorEntity boss) {
      if (boss != null) {
         if (boss.level() instanceof ServerLevel level) {
            CompoundTag nbt = boss.getPersistentData();
            long now = level.getGameTime();
            if (!nbt.getBoolean("thedulling_devastator_intro_done")) {
               nbt.putLong("thedulling_next_attack_tick", -1L);
            } else {
               LivingEntity target = boss.getTarget();
               if (target != null && target.isAlive()) {
                  double distSqr = boss.distanceToSqr(target);
                  if (!nbt.getBoolean("thedulling_dev_attack_active") && distSqr > 256.0) {
                     nbt.putLong("thedulling_next_attack_tick", -1L);
                  } else if (nbt.getBoolean("thedulling_dev_attack_active")) {
                     tickActiveAttack(level, boss, target, now);
                  } else {
                     long meleeLockUntil = nbt.getLong("thedulling_melee_lock_until");
                     boolean meleeActive = nbt.getBoolean("thedulling_melee_active");
                     if (!meleeActive && now >= meleeLockUntil) {
                        long next = nbt.getLong("thedulling_next_attack_tick");
                        if (next < 0L) {
                           next = scheduleNext(boss, now, meleeLockUntil);
                        } else if (next < meleeLockUntil) {
                           next = meleeLockUntil;
                           nbt.putLong("thedulling_next_attack_tick", meleeLockUntil);
                        }

                        if (now >= next) {
                           if (!meleeActive && now >= meleeLockUntil) {
                              startRandomAttack(level, boss, target, now);
                           } else {
                              long pushed = Math.max(meleeLockUntil, now + 5L);
                              nbt.putLong("thedulling_next_attack_tick", pushed);
                           }
                        }
                     }
                  }
               } else {
                  stopAttack(boss);
                  nbt.putLong("thedulling_next_attack_tick", -1L);
               }
            }
         }
      }
   }

   private static void startRandomAttack(ServerLevel level, DevastatorEntity boss, LivingEntity target, long now) {
      CompoundTag nbt = boss.getPersistentData();
      int last = nbt.getInt("thedulling_dev_last_attack");
      double distSqr = boss.distanceToSqr(target);
      int chosen = pickAttackWithConstraints(boss, last, distSqr);
      nbt.putInt("thedulling_dev_last_attack", chosen);
      nbt.putBoolean("thedulling_dev_attack_active", true);
      nbt.putInt("thedulling_dev_attack_type", chosen);
      nbt.putInt("thedulling_dev_attack_age", 0);
      nbt.putLong("thedulling_next_attack_tick", -1L);
      nbt.putBoolean("thedulling_attack_active", true);
      if (chosen == 1) {
         nbt.putInt("thedulling_dev_a1_stage", 0);
         nbt.putBoolean("thedulling_dev_a1_was_air", false);
         nbt.putDouble("thedulling_dev_a1_tx", target.getX());
         nbt.putDouble("thedulling_dev_a1_tz", target.getZ());
      } else if (chosen == 6) {
         nbt.putBoolean("thedulling_dev_a6_was_air", false);
         nbt.putDouble("thedulling_dev_a6_dx", 0.0);
         nbt.putDouble("thedulling_dev_a6_dz", 0.0);
      }

      switch (chosen) {
         case 2:
            if (boss.distanceToSqr(target) > 64.0) {
               endAttack(boss, now);
               return;
            }

            if (!boss.onGround()) {
               endAttack(boss, now);
               return;
            }

            freezeHorizontal(boss);
            DevastatorJumpProcedure.execute(boss);
            break;
         case 3:
            freezeHorizontal(boss);
            DevastatorSpitProcedure.execute(boss);
            break;
         case 4:
            spawnExplodingPillars(level, boss, target);
            break;
         case 5:
            spawnArcaneEnergy(level, boss, target);
         case 6:
         default:
            break;
         case 7:
            if (hasNearbyRoller(level, boss, 16.0)) {
               endAttack(boss, now);
               return;
            }

            nbt.putInt("thedulling_dev_a7_spawned", 0);
      }
   }

   private static void tickActiveAttack(ServerLevel level, DevastatorEntity boss, LivingEntity target, long now) {
      CompoundTag nbt = boss.getPersistentData();
      int type = nbt.getInt("thedulling_dev_attack_type");
      int age = nbt.getInt("thedulling_dev_attack_age");
      nbt.putBoolean("thedulling_attack_active", true);
      switch (type) {
         case 1:
            tickAttack1_LeapSmash(level, boss, target, now, age);
            break;
         case 2:
            tickAttack2_Shockwave(level, boss, target, now, age);
            break;
         case 3:
            tickAttack3_DoubleSpit(level, boss, target, now, age);
            break;
         case 4:
            if (age >= 40) {
               endAttack(boss, now);
            }
            break;
         case 5:
            if (age == 20) {
               spawnArcaneEnergy(level, boss, target);
            }

            if (age >= 21) {
               endAttack(boss, now);
            }
            break;
         case 6:
            tickAttack6_RepositionAndShoot(level, boss, target, now, age);
            break;
         case 7:
            tickAttack7_SpawnRollersSpaced(level, boss, now, age);
            break;
         default:
            endAttack(boss, now);
      }

      if (nbt.getBoolean("thedulling_dev_attack_active")) {
         nbt.putInt("thedulling_dev_attack_age", age + 1);
      }
   }

   private static void endAttack(DevastatorEntity boss, long now) {
      CompoundTag nbt = boss.getPersistentData();
      nbt.putBoolean("thedulling_dev_attack_active", false);
      nbt.putInt("thedulling_dev_attack_type", 0);
      nbt.putInt("thedulling_dev_attack_age", 0);
      nbt.putBoolean("thedulling_attack_active", false);
      long meleeLockUntil = nbt.getLong("thedulling_melee_lock_until");
      long next = scheduleNext(boss, now, meleeLockUntil);
      nbt.putLong("thedulling_next_attack_tick", next);
   }

   private static void stopAttack(DevastatorEntity boss) {
      CompoundTag nbt = boss.getPersistentData();
      nbt.putBoolean("thedulling_dev_attack_active", false);
      nbt.putInt("thedulling_dev_attack_type", 0);
      nbt.putInt("thedulling_dev_attack_age", 0);
      nbt.putBoolean("thedulling_attack_active", false);
   }

   private static long scheduleNext(DevastatorEntity boss, long now, long meleeLockUntil) {
      int cd = 20 + boss.getRandom().nextInt(11);
      long desired = now + (long)cd;
      if (desired < meleeLockUntil) {
         desired = meleeLockUntil;
      }

      boss.getPersistentData().putLong("thedulling_next_attack_tick", desired);
      return desired;
   }

   private static int pickAttack(DevastatorEntity boss, int last) {
      int attempt = 0;

      int chosen;
      do {
         chosen = 1 + boss.getRandom().nextInt(7);
      } while (chosen == last && ++attempt < 10);

      return chosen;
   }

   private static int pickAttackWithConstraints(DevastatorEntity boss, int last, double distSqr) {
      int attempt = 0;

      int chosen;
      do {
         chosen = 1 + boss.getRandom().nextInt(7);
         attempt++;
      } while ((chosen == last || chosen == 2 && distSqr > 64.0) && attempt < 25);

      if (chosen == 2 && distSqr > 64.0) {
         for (int i = 0; i < 10; i++) {
            int c = 1 + boss.getRandom().nextInt(7);
            if (c != last && c != 2) {
               return c;
            }
         }

         return last != 1 ? 1 : 3;
      } else {
         return chosen;
      }
   }

   private static void tickAttack1_LeapSmash(ServerLevel level, DevastatorEntity boss, LivingEntity target, long now, int age) {
      CompoundTag nbt = boss.getPersistentData();
      boss.getLookControl().setLookAt(target, 30.0F, 30.0F);
      int stage = nbt.getInt("thedulling_dev_a1_stage");
      if (stage == 0) {
         Vec3 look = boss.getLookAngle();
         Vec3 dm = boss.getDeltaMovement();
         if (age >= 10) {
            nbt.putInt("thedulling_dev_a1_stage", 1);
            nbt.putBoolean("thedulling_dev_a1_was_air", false);
            playGrunt(level, boss);
            double tx = nbt.getDouble("thedulling_dev_a1_tx");
            double tz = nbt.getDouble("thedulling_dev_a1_tz");
            Vec3 base = new Vec3(tx - boss.getX(), 0.0, tz - boss.getZ());
            double rawDist = Math.sqrt(base.x * base.x + base.z * base.z);
            if (base.lengthSqr() < 1.0E-4) {
               base = new Vec3(look.x, 0.0, look.z);
               rawDist = 6.0;
            }

            base = flattenNorm(base);
            double baseHoriz = 1.25;
            double up = 0.65;
            DevastatorAttackManager.LeapPlan plan = planSafeLeap(level, boss, base, rawDist, baseHoriz, up, 8.5);
            if (plan == null) {
               endAttack(boss, now);
               return;
            }

            boss.setDeltaMovement(plan.dir.x * plan.horiz, plan.up, plan.dir.z * plan.horiz);
            boss.hasImpulse = true;
         }
      } else {
         boolean wasAir = nbt.getBoolean("thedulling_dev_a1_was_air");
         if (!boss.onGround()) {
            if (!wasAir) {
               nbt.putBoolean("thedulling_dev_a1_was_air", true);
            }

            spawnEyeTrail(level, boss);
            if (level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
               breakBlocksInHitboxAboveFeet(level, boss);
            }
         } else if (wasAir) {
            playModSound(level, boss.blockPosition(), "thedulling:impact", 1.0F, 1.2F);
            level.explode(boss, boss.getX(), boss.getY(), boss.getZ(), 4.0F, ExplosionInteraction.MOB);
            endAttack(boss, now);
         } else {
            if (age >= 40) {
               endAttack(boss, now);
            }
         }
      }
   }

   private static void breakBlocksInHitboxAboveFeet(ServerLevel level, DevastatorEntity boss) {
      AABB bb = boss.getBoundingBox();
      int minX = Mth.floor(bb.minX);
      int maxX = Mth.floor(bb.maxX);
      int minY = Mth.floor(bb.minY);
      int maxY = Mth.floor(bb.maxY);
      int minZ = Mth.floor(bb.minZ);
      int maxZ = Mth.floor(bb.maxZ);
      int breakYMin = minY + 1;
      MutableBlockPos mp = new MutableBlockPos();

      for (int x = minX; x <= maxX; x++) {
         for (int y = breakYMin; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               mp.set(x, y, z);
               if (level.hasChunkAt(mp)) {
                  BlockState st = level.getBlockState(mp);
                  if (!st.isAir() && st.getFluidState().isEmpty() && !st.hasBlockEntity() && !(st.getDestroySpeed(level, mp) < 0.0F)) {
                     level.destroyBlock(mp, false, boss);
                  }
               }
            }
         }
      }
   }

   private static void tickAttack2_Shockwave(ServerLevel level, DevastatorEntity boss, LivingEntity target, long now, int age) {
      if (age == 1) {
         playGrunt(level, boss);
      }

      if (age == 19) {
         if (boss.distanceToSqr(target) > 64.0) {
            fireDullshotTrio(level, boss, target);
            endAttack(boss, now);
            return;
         }

         playModSound(level, boss.blockPosition(), "thedulling:impact", 1.0F, 1.2F);
         VanityWaveManager.Settings s = VanityWaveManager.Settings.defaults()
            .maxRing(6)
            .stepTicks(1)
            .findSolidRange(2, 2)
            .baseUpVel(0.85)
            .upVelClamp(0.3, 1.0)
            .popHeight(1.2F)
            .anim(1, 3, 1, 6);
         VanityWaveManager.start(level, boss.blockPosition(), s);
         double y0 = boss.getY();
         AABB box = boss.getBoundingBox().inflate(6.0, 1.0, 6.0);

         for (LivingEntity e : level.getEntitiesOfClass(
            LivingEntity.class, box, ex -> ex != boss && ex.isAlive() && Math.abs(ex.getY() - y0) <= 1.0 && !ex.getType().is(DULL_TAG)
         )) {
            e.hurt(level.damageSources().mobAttack(boss), 12.0F);
            e.setDeltaMovement(0.0, 1.1, 0.0);
            e.hasImpulse = true;
         }
      }

      if (age >= 30) {
         endAttack(boss, now);
      }
   }

   private static void tickAttack3_DoubleSpit(ServerLevel level, DevastatorEntity boss, LivingEntity target, long now, int age) {
      freezeHorizontal(boss);
      boss.getLookControl().setLookAt(target, 30.0F, 30.0F);
      if (age == 19) {
         fireSpitFan(level, boss, target, false);
      }

      if (age == 28) {
         DevastatorSpitProcedure.execute(boss);
      }

      if (age == 47) {
         fireSpitFan(level, boss, target, true);
      }

      if (age >= 56) {
         endAttack(boss, now);
      }
   }

   private static void fireSpitFan(ServerLevel level, DevastatorEntity boss, LivingEntity target, boolean inverted) {
      playDevaSpit(level, boss);
      Vec3 spawn = new Vec3(boss.getX(), boss.getEyeY() - 0.2, boss.getZ());
      Vec3 baseDir = target.getEyePosition().subtract(spawn);
      if (baseDir.lengthSqr() < 1.0E-6) {
         baseDir = boss.getLookAngle();
      }

      baseDir = baseDir.normalize();
      float[] deg = new float[]{-45.0F, -22.5F, 0.0F, 22.5F, 45.0F};

      for (int i = 0; i < 5; i++) {
         boolean torturedSoul;
         if (!inverted) {
            torturedSoul = i == 0 || i == 2 || i == 4;
         } else {
            torturedSoul = i == 1 || i == 3;
         }

         Vec3 dir = baseDir.yRot((float)Math.toRadians((double)deg[i])).normalize();
         if (torturedSoul) {
            spawnAndShoot(level, (EntityType<?>)ThedullingModEntities.TORTURED_SOUL.get(), boss, spawn, dir, 0.35F, 0.0F);
         } else {
            spawnAndShoot(level, (EntityType<?>)ThedullingModEntities.SLAGSHOT.get(), boss, spawn, dir, 0.55F, 0.0F);
         }
      }
   }

   private static void spawnExplodingPillars(ServerLevel level, DevastatorEntity boss, LivingEntity target) {
      BlockPos center = target.blockPosition();

      for (BlockPos p : findStandablePositionsNearY(level, center, 3, 4)) {
         spawnMobWithFinalize(level, (EntityType<?>)ThedullingModEntities.EXPLODING_PILLAR.get(), p, boss);
      }
   }

   private static void spawnArcaneEnergy(ServerLevel level, DevastatorEntity boss, LivingEntity target) {
      double x = boss.getX();
      double y = boss.getY() + 3.0;
      double z = boss.getZ();
      Vec3 to = target.getEyePosition().subtract(new Vec3(x, y, z)).normalize().scale(0.2);
      ArcaneEnergyEntity ae = new ArcaneEnergyEntity((EntityType<? extends ArcaneEnergyEntity>)ThedullingModEntities.ARCANE_ENERGY.get(), level);
      ae.moveTo(x, y, z, boss.getYRot(), boss.getXRot());
      ae.initFromShooter(boss, target, to);
      level.addFreshEntity(ae);
      burstEye(level, x, y, z, 28, 0.6, 0.4, 0.6);
      playCurse(level, boss, BlockPos.containing(x, y, z));
   }

   private static void tickAttack6_RepositionAndShoot(ServerLevel level, DevastatorEntity boss, LivingEntity target, long now, int age) {
      CompoundTag nbt = boss.getPersistentData();
      if (age == 0) {
         boss.getNavigation().stop();
         Vec3 toTarget = target.position().subtract(boss.position());
         Vec3 away = boss.position().subtract(target.position());
         Vec3 left = new Vec3(-toTarget.z, 0.0, toTarget.x);
         Vec3 right = new Vec3(toTarget.z, 0.0, -toTarget.x);
         Vec3 chosen = chooseNonCloserStrafe(level, boss, target, away, left, right);
         nbt.putDouble("thedulling_dev_a6_dx", chosen.x);
         nbt.putDouble("thedulling_dev_a6_dz", chosen.z);
         nbt.putBoolean("thedulling_dev_a6_was_air", false);
         if (chosen.lengthSqr() < 1.0E-6) {
            if (boss.getRandom().nextBoolean()) {
               fireSlagshotTrio(level, boss, target);
            } else {
               spawnArcaneEnergy(level, boss, target);
            }

            endAttack(boss, now);
         } else {
            playGrunt(level, boss);
            double horiz = 0.95;
            double up = 0.55;
            Vec3 dm = boss.getDeltaMovement();
            boss.setDeltaMovement(chosen.x * horiz, up, chosen.z * horiz);
            boss.hasImpulse = true;
         }
      } else {
         boolean wasAir = nbt.getBoolean("thedulling_dev_a6_was_air");
         if (!boss.onGround()) {
            if (!wasAir) {
               nbt.putBoolean("thedulling_dev_a6_was_air", true);
            }

            spawnEyeTrail(level, boss);
         } else {
            if (wasAir || age >= 14) {
               if (boss.getRandom().nextBoolean()) {
                  fireSlagshotTrio(level, boss, target);
               } else {
                  spawnArcaneEnergy(level, boss, target);
               }

               endAttack(boss, now);
            }
         }
      }
   }

   private static Vec3 chooseNonCloserStrafe(ServerLevel level, DevastatorEntity boss, LivingEntity target, Vec3 away, Vec3 left, Vec3 right) {
      Vec3 toTarget = target.position().subtract(boss.position());
      double curDistSqr = boss.distanceToSqr(target);
      Vec3[] candidates = new Vec3[]{flattenNorm(away), flattenNorm(left), flattenNorm(right)};

      for (Vec3 c : candidates) {
         if (!(c.lengthSqr() < 1.0E-6)
            && doesNotMoveCloser(boss, target, c, curDistSqr)
            && isClearLeapPath(level, boss, c, 5.5)
            && hasSafeLandingInDirection(level, boss, c, 5.5)) {
            return c;
         }
      }

      for (Vec3 cx : candidates) {
         if (!(cx.lengthSqr() < 1.0E-6) && doesNotMoveCloser(boss, target, cx, curDistSqr)) {
            return cx;
         }
      }

      for (Vec3 cxx : candidates) {
         if (!(cxx.lengthSqr() < 1.0E-6) && isClearLeapPath(level, boss, cxx, 5.5) && hasSafeLandingInDirection(level, boss, cxx, 5.5)) {
            return cxx;
         }
      }

      return new Vec3(0.0, 0.0, 0.0);
   }

   private static void tickAttack7_SpawnRollersSpaced(ServerLevel level, DevastatorEntity boss, long now, int age) {
      CompoundTag nbt = boss.getPersistentData();
      if (age == 0 || age == 5) {
         int spawned = nbt.getInt("thedulling_dev_a7_spawned");
         if (spawned < 2) {
            boolean ok = spawnOneRollerWithFX(level, boss);
            if (ok) {
               nbt.putInt("thedulling_dev_a7_spawned", spawned + 1);
            }
         }
      }

      if (age >= 20) {
         endAttack(boss, now);
      }
   }

   private static boolean spawnOneRollerWithFX(ServerLevel level, DevastatorEntity boss) {
      BlockPos center = boss.blockPosition();
      List<BlockPos> candidates = new ArrayList<>();
      int r = 3;

      for (int dx = -r; dx <= r; dx++) {
         for (int dz = -r; dz <= r; dz++) {
            double dist = Math.sqrt((double)(dx * dx + dz * dz));
            if (!(dist < 1.5) && !(dist > 3.0)) {
               BlockPos p = center.offset(dx, 0, dz);

               for (int dy = -2; dy <= 2; dy++) {
                  BlockPos pp = p.offset(0, dy, 0);
                  if (isStandable(level, pp)) {
                     candidates.add(pp.immutable());
                     break;
                  }
               }
            }
         }
      }

      candidates.sort(Comparator.comparingInt(a -> boss.getRandom().nextInt()));

      for (BlockPos p : candidates) {
         if (spawnMobWithFinalize(level, (EntityType<?>)ThedullingModEntities.ROLLER.get(), p, boss)) {
            double x = (double)p.getX() + 0.5;
            double y = (double)p.getY() + 0.1;
            double z = (double)p.getZ() + 0.5;
            level.sendParticles(ParticleTypes.SQUID_INK, x, y, z, 18, 0.35, 0.2, 0.35, 0.02);
            burstEye(level, x, y, z, 22, 0.35, 0.2, 0.35);
            level.playSound(null, BlockPos.containing(x, y, z), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.6F, 0.5F);
            return true;
         }
      }

      return false;
   }

   private static Vec3 flattenNorm(Vec3 v) {
      Vec3 f = new Vec3(v.x, 0.0, v.z);
      return f.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 0.0) : f.normalize();
   }

   private static boolean doesNotMoveCloser(DevastatorEntity boss, LivingEntity target, Vec3 dir, double curDistSqr) {
      Vec3 newPos = boss.position().add(dir.scale(4.0));
      double newDistSqr = newPos.distanceToSqr(target.position());
      return newDistSqr >= curDistSqr - 0.25;
   }

   private static boolean isClearLeapPath(ServerLevel level, DevastatorEntity boss, Vec3 dir, double length) {
      Vec3 start = boss.position().add(0.0, (double)boss.getBbHeight() * 0.5, 0.0);
      Vec3 end = start.add(dir.scale(length));
      HitResult hit = level.clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, boss));
      return hit.getType() == Type.MISS;
   }

   private static void fireSlagshotTrio(ServerLevel level, DevastatorEntity boss, LivingEntity target) {
      playDevaSpit(level, boss);
      Vec3 spawn = new Vec3(boss.getX(), boss.getEyeY() - 0.2, boss.getZ());
      Vec3 baseDir = target.getEyePosition().subtract(spawn);
      if (baseDir.lengthSqr() < 1.0E-6) {
         baseDir = boss.getLookAngle();
      }

      baseDir = baseDir.normalize();
      float[] deg = new float[]{-30.0F, 0.0F, 30.0F};

      for (float d : deg) {
         Vec3 dir = baseDir.yRot((float)Math.toRadians((double)d)).normalize();
         spawnAndShoot(level, (EntityType<?>)ThedullingModEntities.SLAGSHOT.get(), boss, spawn, dir, 0.6F, 0.0F);
      }
   }

   private static void fireDullshotTrio(ServerLevel level, DevastatorEntity boss, LivingEntity target) {
      playDevaSpit(level, boss);
      Vec3 spawn = new Vec3(boss.getX(), boss.getEyeY() - 0.2, boss.getZ());
      Vec3 baseDir = target.getEyePosition().subtract(spawn);
      if (baseDir.lengthSqr() < 1.0E-6) {
         baseDir = boss.getLookAngle();
      }

      baseDir = baseDir.normalize();
      float[] deg = new float[]{-30.0F, 0.0F, 30.0F};

      for (float d : deg) {
         Vec3 dir = baseDir.yRot((float)Math.toRadians((double)d)).normalize();
         spawnAndShoot(level, (EntityType<?>)ThedullingModEntities.DULLSHOT.get(), boss, spawn, dir, 0.6F, 0.0F);
      }
   }

   private static boolean hasNearbyRoller(ServerLevel level, DevastatorEntity boss, double range) {
      AABB box = boss.getBoundingBox().inflate(range, range, range);
      return !level.getEntitiesOfClass(Entity.class, box, e -> e != boss && e.isAlive() && e.getType() == ThedullingModEntities.ROLLER.get()).isEmpty();
   }

   private static int clearanceBlocksFor(Entity e) {
      return Math.max(2, (int)Math.ceil((double)e.getBbHeight()));
   }

   private static boolean isStandableForEntity(ServerLevel level, BlockPos feetPos, int clearanceBlocks) {
      if (level.hasChunkAt(feetPos) && level.hasChunkAt(feetPos.below())) {
         BlockPos below = feetPos.below();
         BlockState floor = level.getBlockState(below);
         if (floor.isAir()) {
            return false;
         } else if (!floor.getFluidState().isEmpty()) {
            return false;
         } else if (!floor.isFaceSturdy(level, below, Direction.UP)) {
            return false;
         } else {
            for (int i = 0; i < clearanceBlocks; i++) {
               BlockPos p = feetPos.above(i);
               if (!level.hasChunkAt(p)) {
                  return false;
               }

               BlockState st = level.getBlockState(p);
               if (!st.getFluidState().isEmpty()) {
                  return false;
               }

               if (!st.getCollisionShape(level, p).isEmpty()) {
                  return false;
               }
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private static BlockPos findSafeLandingNear(ServerLevel level, Entity e, BlockPos approx, int radiusXZ, int maxRise, int maxDrop) {
      int clearance = clearanceBlocksFor(e);
      int baseY = approx.getY();
      BlockPos best = null;
      double bestScore = Double.MAX_VALUE;

      for (int dx = -radiusXZ; dx <= radiusXZ; dx++) {
         for (int dz = -radiusXZ; dz <= radiusXZ; dz++) {
            int x = approx.getX() + dx;
            int z = approx.getZ() + dz;

            for (int dy = maxRise; dy >= -maxDrop; dy--) {
               BlockPos feet = new BlockPos(x, baseY + dy, z);
               if (isStandableForEntity(level, feet, clearance)) {
                  double score = (double)(dx * dx + dz * dz) + (double)Math.abs(dy) * 0.25;
                  if (score < bestScore) {
                     bestScore = score;
                     best = feet;
                  }
               }
            }
         }
      }

      return best;
   }

   private static boolean hasSafeLandingInDirection(ServerLevel level, DevastatorEntity boss, Vec3 dir, double horizDist) {
      if (dir.lengthSqr() < 1.0E-6) {
         return false;
      } else {
         BlockPos approx = BlockPos.containing(boss.getX() + dir.x * horizDist, boss.getY(), boss.getZ() + dir.z * horizDist);
         return findSafeLandingNear(level, boss, approx, 2, 4, 16) != null;
      }
   }

   private static DevastatorAttackManager.LeapPlan planSafeLeap(
      ServerLevel level, DevastatorEntity boss, Vec3 baseDirNorm, double rawDist, double baseHoriz, double up, double maxDist
   ) {
      double desiredDist = Mth.clamp(rawDist, 2.5, maxDist);
      float[] yawDeg = new float[]{0.0F, 20.0F, -20.0F, 35.0F, -35.0F, 50.0F, -50.0F};
      double[] mult = new double[]{1.0, 0.85, 0.7, 0.55};

      for (float yd : yawDeg) {
         Vec3 dir = baseDirNorm.yRot((float)Math.toRadians((double)yd));
         if (!(dir.lengthSqr() < 1.0E-6)) {
            dir = flattenNorm(dir);

            for (double m : mult) {
               double dist = desiredDist * m;
               if (isClearLeapPath(level, boss, dir, dist + 1.0) && hasSafeLandingInDirection(level, boss, dir, dist)) {
                  double horiz = baseHoriz * (dist / desiredDist);
                  horiz = Mth.clamp(horiz, 0.65, baseHoriz);
                  return new DevastatorAttackManager.LeapPlan(dir, horiz, up);
               }
            }
         }
      }

      return null;
   }

   private static void freezeHorizontal(DevastatorEntity boss) {
      boss.getNavigation().stop();
      boss.zza = 0.0F;
      boss.xxa = 0.0F;
      boss.yya = 0.0F;
      Vec3 dm = boss.getDeltaMovement();
      boss.setDeltaMovement(0.0, dm.y, 0.0);
   }

   private static List<BlockPos> findStandablePositionsNearY(ServerLevel level, BlockPos center, int radius, int max) {
      int cy = center.getY();
      List<BlockPos> out = new ArrayList<>();
      List<BlockPos> candidates = new ArrayList<>();

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dz = -radius; dz <= radius; dz++) {
            for (int dy = -2; dy <= 2; dy++) {
               BlockPos p = center.offset(dx, dy, dz);
               if (isStandable(level, p)) {
                  candidates.add(p.immutable());
               }
            }
         }
      }

      candidates.sort(
         Comparator.<BlockPos>comparingInt(px -> Math.abs(px.getY() - cy))
            .thenComparingInt(px -> (px.getX() - center.getX()) * (px.getX() - center.getX()) + (px.getZ() - center.getZ()) * (px.getZ() - center.getZ()))
      );

      for (BlockPos p : candidates) {
         if (out.size() >= max) {
            break;
         }

         boolean tooClose = false;
         Iterator var15 = out.iterator();

         while (true) {
            if (var15.hasNext()) {
               BlockPos q = (BlockPos)var15.next();
               if (!(q.distSqr(p) <= 1.0)) {
                  continue;
               }

               tooClose = true;
            }

            if (!tooClose) {
               out.add(p);
            }
            break;
         }
      }

      return out;
   }

   private static boolean isStandable(ServerLevel level, BlockPos pos) {
      if (!level.hasChunkAt(pos)) {
         return false;
      } else {
         BlockPos below = pos.below();
         if (!level.hasChunkAt(below)) {
            return false;
         } else {
            BlockState st = level.getBlockState(pos);
            BlockState stAbove = level.getBlockState(pos.above());
            BlockState stBelow = level.getBlockState(below);
            if (!st.isAir()) {
               return false;
            } else if (!stAbove.isAir()) {
               return false;
            } else {
               return stBelow.isAir() ? false : stBelow.isFaceSturdy(level, below, Direction.UP);
            }
         }
      }
   }

   private static boolean spawnMobWithFinalize(ServerLevel level, EntityType<?> type, BlockPos pos, Entity ownerForTeam) {
      Entity e = type.create(level);
      if (e == null) {
         return false;
      } else {
         e.moveTo((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
         if (e instanceof Mob m) {
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null, null);
         }

         level.addFreshEntity(e);
         return true;
      }
   }

   private static void spawnAndShoot(ServerLevel level, EntityType<?> projType, LivingEntity owner, Vec3 spawn, Vec3 dir, float speed, float inaccuracy) {
      Entity e = projType.create(level);
      if (e != null) {
         e.moveTo(spawn.x, spawn.y, spawn.z, owner.getYRot(), owner.getXRot());
         if (e instanceof Projectile p) {
            p.setOwner(owner);
            p.shoot(dir.x, dir.y, dir.z, speed, inaccuracy);
         } else if (e instanceof AbstractArrow a) {
            a.setOwner(owner);
            a.shoot(dir.x, dir.y, dir.z, speed, inaccuracy);
         } else {
            e.setDeltaMovement(dir.scale((double)speed));
         }

         level.addFreshEntity(e);
      }
   }

   private static SimpleParticleType getEyeParticle() {
      ParticleType<?> t = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(EYE_PARTICLE_ID);
      return t instanceof SimpleParticleType s ? s : null;
   }

   private static void spawnEyeTrail(ServerLevel level, Entity e) {
      SimpleParticleType eye = getEyeParticle();
      if (eye != null) {
         double r = Math.max(0.25, (double)e.getBbWidth() * 0.5);
         double y = e.getY() + (double)e.getBbHeight() * 0.5;
         int count = 12 + (int)(r * 10.0);
         level.sendParticles(eye, e.getX(), y, e.getZ(), count, r, (double)e.getBbHeight() * 0.35, r, 0.01);
      }
   }

   private static void burstEye(ServerLevel level, double x, double y, double z, int count, double dx, double dy, double dz) {
      SimpleParticleType eye = getEyeParticle();
      if (eye != null) {
         level.sendParticles(eye, x, y, z, count, dx, dy, dz, 0.02);
      }
   }

   private static void playModSound(ServerLevel level, BlockPos pos, String id, float volume, float pitch) {
      SoundEvent s = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath(id));
      if (s != null) {
         level.playSound(null, pos, s, SoundSource.HOSTILE, volume, pitch);
      }
   }

   private static void playDevaSpit(ServerLevel level, DevastatorEntity boss) {
      float pitch = 1.0F + (boss.getRandom().nextFloat() - 0.5F) * 0.16F;
      playModSound(level, boss.blockPosition(), "thedulling:devaspit", 2.0F, pitch);
   }

   private static void playCurse(ServerLevel level, DevastatorEntity boss, BlockPos pos) {
      float pitch = 0.2F + (boss.getRandom().nextFloat() - 0.5F) * 0.16F;
      playModSound(level, pos, "thedulling:dullshot", 0.5F, pitch);
   }

   private static void playGrunt(ServerLevel level, DevastatorEntity boss) {
      float pitch = 1.0F + (boss.getRandom().nextFloat() - 0.5F) * 0.16F;
      playModSound(level, boss.blockPosition(), "thedulling:grunt", 1.0F, pitch);
   }

   private static final class LeapPlan {
      final Vec3 dir;
      final double horiz;
      final double up;

      LeapPlan(Vec3 dir, double horiz, double up) {
         this.dir = dir;
         this.horiz = horiz;
         this.up = up;
      }
   }
}
