package net.mcreator.thedulling;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.mcreator.thedulling.entity.BurgeoningEntity;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

public final class BurgeoningSolarHandler {
   private static final int ATTACK_MIN_COOLDOWN = 80;
   private static final int ATTACK_MAX_COOLDOWN = 120;
   private static final int ATTACK_DURATION = 80;
   private static final int ATTACK_WINDUP_TICKS = 10;
   private static final int ATTACK_AIM_LAG_TICKS = 10;
   private static final double ATTACK_RANGE = 16.0;
   private static final double ATTACK_TRACK_SPEED_RAD = Math.toRadians(1.25);
   private static final double HEAL_RANGE = 8.0;
   private static final int WALK_BONEMEAL_INTERVAL = 10;
   private static final int BEAM_BONEMEAL_INTERVAL = 5;
   private static final float NORMAL_ATTACK_DAMAGE = 5.0F;
   private static final float WEAKENED_ATTACK_DAMAGE = 2.0F;
   private static final float NORMAL_HEAL_AMOUNT = 1.0F;
   private static final float WEAKENED_HEAL_AMOUNT = 0.5F;
   private static final int NORMAL_HEAL_INTERVAL = 20;
   private static final int WEAKENED_HEAL_INTERVAL = 20;
   private static final int NORMAL_ATTACK_SOUND_INTERVAL = 10;
   private static final int WEAKENED_ATTACK_SOUND_INTERVAL = 16;
   private static final int NORMAL_HEAL_SOUND_INTERVAL = 10;
   private static final int WEAKENED_HEAL_SOUND_INTERVAL = 16;
   private static final ResourceLocation SOLARBEAM_SOUND_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "solarbeam");
   private static final ResourceKey<DamageType> SOLAR_DAMAGE_KEY = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "solar_damage")
   );
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final Map<BurgeoningEntity, BurgeoningSolarHandler.ServerState> SERVER_STATE = new WeakHashMap<>();

   private BurgeoningSolarHandler() {
   }

   public static void tick(BurgeoningEntity entity) {
      if (entity.level() instanceof ServerLevel level) {
         if (entity.isAlive() && !entity.isRemoved()) {
            boolean weakened = DullingWorldData.get(level).isEclipseModeActive();
            entity.setWeakenedSolar(weakened);
            BurgeoningSolarHandler.ServerState state = SERVER_STATE.computeIfAbsent(entity, BurgeoningSolarHandler.ServerState::new);
            long gameTime = level.getGameTime();
            if (state.attackTicksRemaining <= 0 && state.attackCooldown > 0) {
               state.attackCooldown--;
            }

            if (gameTime % 40L == 0L && !state.bonemealThrottle.isEmpty()) {
               state.bonemealThrottle.entrySet().removeIf(e -> gameTime - e.getValue() > 20L);
            }

            doWalkingBonemeal(entity, level, gameTime);
            LivingEntity hostileTarget = entity.getTarget();
            if (isValidAttackTarget(entity, hostileTarget)) {
               state.healTarget = null;
               tickAttack(entity, level, state, hostileTarget, gameTime, weakened);
            } else {
               tickHealing(entity, level, state, gameTime, weakened);
            }
         } else {
            SERVER_STATE.remove(entity);
         }
      }
   }

   private static void tickAttack(
      BurgeoningEntity entity, ServerLevel level, BurgeoningSolarHandler.ServerState state, LivingEntity target, long gameTime, boolean weakened
   ) {
      Vec3 delayedTargetEye = recordAndGetDelayedTargetEye(state, target);
      if (state.attackTicksRemaining <= 0) {
         if (state.attackCooldown > 0) {
            clearBeam(entity);
            return;
         }

         if (state.attackWindupTicks <= 0) {
            state.attackWindupTicks = 10;
            clearBeam(entity);
         }

         if (state.attackWindupTicks > 0) {
            state.attackWindupTicks--;
            entity.getLookControl().setLookAt(target, 30.0F, 30.0F);
            clearBeam(entity);
            if (state.attackWindupTicks > 0) {
               return;
            }

            state.attackTicksRemaining = 80;
            state.attackCooldown = 80 + entity.getRandom().nextInt(41);
            Vec3 start = entity.getSolarOrbWorldPos(1.0F);
            Vec3 desired = delayedTargetEye.subtract(start);
            if (desired.lengthSqr() > 1.0E-6) {
               state.currentBeamDir = desired.normalize();
            }
         }
      }

      Vec3 start = entity.getSolarOrbWorldPos(1.0F);
      Vec3 desiredDir = delayedTargetEye.subtract(start);
      if (desiredDir.lengthSqr() > 1.0E-6) {
         state.currentBeamDir = rotateToward(state.currentBeamDir, desiredDir.normalize(), ATTACK_TRACK_SPEED_RAD);
      }

      Vec3 end = start.add(state.currentBeamDir.scale(16.0));
      entity.setSolarMode(1);
      entity.setSolarBeamEnd(end);
      entity.getLookControl().setLookAt(target, 30.0F, 30.0F);
      bonemealAlongBeam(level, start, end, state, gameTime);
      if ((entity.tickCount & 1) == 0) {
         damageAlongBeam(entity, level, start, end, weakened);
      }

      int soundInterval = weakened ? 16 : 10;
      if (entity.tickCount % soundInterval == 0) {
         float pitch = weakened ? 0.68F + entity.getRandom().nextFloat() * 0.14F : 0.92F + entity.getRandom().nextFloat() * 0.16F;
         level.playSound(
            null, start.x, start.y, start.z, (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(SOLARBEAM_SOUND_ID), SoundSource.HOSTILE, 1.2F, pitch
         );
      }

      state.attackTicksRemaining--;
      if (state.attackTicksRemaining <= 0) {
         clearBeam(entity);
      }
   }

   private static Vec3 recordAndGetDelayedTargetEye(BurgeoningSolarHandler.ServerState state, LivingEntity target) {
      if (state.trackedAttackTarget != target) {
         state.trackedAttackTarget = target;
         state.targetEyeHistory.clear();
      }

      Vec3 current = target.getEyePosition();
      state.targetEyeHistory.addLast(current);

      while (state.targetEyeHistory.size() > 11) {
         state.targetEyeHistory.removeFirst();
      }

      Vec3 delayed = state.targetEyeHistory.peekFirst();
      return delayed != null ? delayed : current;
   }

   private static void tickHealing(BurgeoningEntity entity, ServerLevel level, BurgeoningSolarHandler.ServerState state, long gameTime, boolean weakened) {
      state.attackTicksRemaining = 0;
      state.attackWindupTicks = 0;
      state.trackedAttackTarget = null;
      state.targetEyeHistory.clear();
      if (!entity.canUseSolarHealing(gameTime)) {
         state.healTarget = null;
         clearBeam(entity);
      } else {
         LivingEntity target = state.healTarget;
         if (!isValidHealTarget(entity, target)) {
            target = findBestHealTarget(entity);
            state.healTarget = target;
         }

         if (target == null) {
            clearBeam(entity);
         } else {
            Vec3 start = entity.getSolarOrbWorldPos(1.0F);
            Vec3 end = target.getBoundingBox().getCenter().add(0.0, (double)target.getBbHeight() * 0.15, 0.0);
            entity.setSolarMode(2);
            entity.setSolarBeamEnd(end);
            entity.getLookControl().setLookAt(target, 25.0F, 25.0F);
            int healInterval = weakened ? 20 : 20;
            float healAmount = weakened ? 0.5F : 1.0F;
            if (entity.tickCount % healInterval == 0 && target.getHealth() < target.getMaxHealth()) {
               target.heal(healAmount);
            }

            if (entity.tickCount % 4 == 0) {
               level.sendParticles(ParticleTypes.HAPPY_VILLAGER, end.x, end.y, end.z, 1, 0.16, 0.16, 0.16, 0.0);
               if (weakened) {
                  level.sendParticles(new DustParticleOptions(new Vector3f(0.72F, 0.88F, 1.0F), 1.0F), end.x, end.y, end.z, 1, 0.12, 0.12, 0.12, 0.0);
               } else {
                  level.sendParticles(new DustParticleOptions(new Vector3f(0.35F, 1.0F, 0.35F), 1.0F), end.x, end.y, end.z, 1, 0.12, 0.12, 0.12, 0.0);
               }

               if (entity.tickCount % 8 == 0) {
                  level.sendParticles(ParticleTypes.HEART, end.x, end.y + 0.12, end.z, 1, 0.08, 0.06, 0.08, 0.0);
               }
            }

            int soundInterval = weakened ? 16 : 10;
            if (entity.tickCount % soundInterval == 0) {
               float pitch = weakened ? 0.82F + entity.getRandom().nextFloat() * 0.14F : 1.18F + entity.getRandom().nextFloat() * 0.18F;
               level.playSound(
                  null, start.x, start.y, start.z, (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(SOLARBEAM_SOUND_ID), SoundSource.HOSTILE, 1.0F, pitch
               );
            }

            if (target.getHealth() >= target.getMaxHealth() - 0.01F) {
               state.healTarget = null;
            }
         }
      }
   }

   private static void clearBeam(BurgeoningEntity entity) {
      entity.setSolarMode(0);
      entity.setSolarBeamEnd(entity.getSolarOrbWorldPos(1.0F));
   }

   private static boolean isValidAttackTarget(BurgeoningEntity entity, LivingEntity target) {
      return target != null && target.isAlive() ? entity.distanceToSqr(target) <= 576.0 : false;
   }

   private static boolean canSolarDamage(BurgeoningEntity entity, LivingEntity target) {
      if (target == null || !target.isAlive() || target == entity) {
         return false;
      } else {
         return target == entity.getTarget() ? true : target.getType().is(DULL_TAG);
      }
   }

   private static void damageAlongBeam(BurgeoningEntity entity, ServerLevel level, Vec3 start, Vec3 end, boolean weakened) {
      double broadRadius = weakened ? 0.8 : 1.6;
      AABB box = new AABB(start, end).inflate(broadRadius);
      List<LivingEntity> hitList = level.getEntitiesOfClass(LivingEntity.class, box, e -> canSolarDamage(entity, e));
      float damage = weakened ? 2.0F : 5.0F;

      for (LivingEntity living : hitList) {
         if (beamIntersectsHitbox(start, end, living.getBoundingBox(), weakened)) {
            living.hurt(solarDamage(level, entity), damage);
         }
      }
   }

   private static boolean beamIntersectsHitbox(Vec3 start, Vec3 end, AABB box, boolean weakened) {
      double maxBeamRadius = beamRadiusAtT(0.0, weakened);
      if (box.inflate(maxBeamRadius).clip(start, end).isEmpty()) {
         return false;
      } else {
         Vec3 delta = end.subtract(start);
         double length = delta.length();
         if (length < 1.0E-6) {
            return false;
         } else {
            int samples = Mth.clamp(Mth.ceil(length * 4.0), 16, 80);

            for (int i = 0; i <= samples; i++) {
               double t = (double)i / (double)samples;
               Vec3 point = start.add(delta.scale(t));
               double beamRadius = beamRadiusAtT(t, weakened);
               if (box.inflate(beamRadius).contains(point)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private static double beamRadiusAtT(double t, boolean weakened) {
      double beamRadius = weakened ? 0.13 : 0.26;
      if (t > 0.78) {
         double k = (1.0 - t) / 0.22;
         beamRadius *= Mth.clamp(k, 0.12, 1.0);
      }

      return beamRadius;
   }

   private static DamageSource solarDamage(ServerLevel level, Entity source) {
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SOLAR_DAMAGE_KEY), source, source);
   }

   private static LivingEntity findBestHealTarget(BurgeoningEntity entity) {
      List<LivingEntity> nearby = entity.level()
         .getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(8.0), e -> e.isAlive() && e.getHealth() < e.getMaxHealth());
      LivingEntity best = null;
      double bestScore = Double.NEGATIVE_INFINITY;

      for (LivingEntity candidate : nearby) {
         if (isValidHealTarget(entity, candidate)) {
            double missing = (double)(candidate.getMaxHealth() - candidate.getHealth());
            double dist = entity.distanceToSqr(candidate);
            double score = missing * 12.0 - dist * 0.08;
            if (candidate instanceof BurgeoningEntity) {
               score += 150.0;
            }

            if (score > bestScore) {
               bestScore = score;
               best = candidate;
            }
         }
      }

      return best;
   }

   private static boolean isValidHealTarget(BurgeoningEntity entity, LivingEntity candidate) {
      if (candidate != null && candidate.isAlive()) {
         if (candidate.getHealth() >= candidate.getMaxHealth()) {
            return false;
         } else if (entity.distanceToSqr(candidate) > 64.0) {
            return false;
         } else if (!entity.hasLineOfSight(candidate)) {
            return false;
         } else if (candidate.getType().is(DULL_TAG)) {
            return false;
         } else {
            return candidate instanceof BurgeoningEntity ? true : isNonHostileToBurgeonings(entity, candidate);
         }
      } else {
         return false;
      }
   }

   private static boolean isNonHostileToBurgeonings(BurgeoningEntity source, LivingEntity candidate) {
      if (candidate == source) {
         return true;
      } else if (candidate instanceof BurgeoningEntity) {
         return true;
      } else if (candidate instanceof Monster) {
         return false;
      } else {
         if (candidate instanceof Mob mob) {
            if (mob.getTarget() instanceof BurgeoningEntity) {
               return false;
            }

            for (BurgeoningEntity burge : source.level().getEntitiesOfClass(BurgeoningEntity.class, candidate.getBoundingBox().inflate(16.0))) {
               if (mob.getTarget() == burge) {
                  return false;
               }
            }
         }

         return !(candidate.getLastHurtByMob() instanceof BurgeoningEntity);
      }
   }

   private static void doWalkingBonemeal(BurgeoningEntity entity, ServerLevel level, long gameTime) {
      if (gameTime % 10L == 0L) {
         double dx = entity.getX() - entity.xOld;
         double dz = entity.getZ() - entity.zOld;
         if (!(dx * dx + dz * dz < 1.0E-5)) {
            double r = Math.max(0.35, (double)entity.getBbWidth() * 0.3);
            tryBonemeal(level, BlockPos.containing(entity.getX(), entity.getY() - 0.1, entity.getZ()));
            tryBonemeal(level, BlockPos.containing(entity.getX(), entity.getY() - 1.0, entity.getZ()));
            tryBonemeal(level, BlockPos.containing(entity.getX() + r, entity.getY() - 0.1, entity.getZ() + r));
            tryBonemeal(level, BlockPos.containing(entity.getX() - r, entity.getY() - 0.1, entity.getZ() + r));
            tryBonemeal(level, BlockPos.containing(entity.getX() + r, entity.getY() - 0.1, entity.getZ() - r));
            tryBonemeal(level, BlockPos.containing(entity.getX() - r, entity.getY() - 0.1, entity.getZ() - r));
            tryBonemeal(level, BlockPos.containing(entity.getX() + r, entity.getY() - 1.0, entity.getZ() + r));
            tryBonemeal(level, BlockPos.containing(entity.getX() - r, entity.getY() - 1.0, entity.getZ() + r));
            tryBonemeal(level, BlockPos.containing(entity.getX() + r, entity.getY() - 1.0, entity.getZ() - r));
            tryBonemeal(level, BlockPos.containing(entity.getX() - r, entity.getY() - 1.0, entity.getZ() - r));
         }
      }
   }

   private static void bonemealAlongBeam(ServerLevel level, Vec3 start, Vec3 end, BurgeoningSolarHandler.ServerState state, long gameTime) {
      Vec3 delta = end.subtract(start);
      double length = delta.length();
      if (!(length < 1.0E-6)) {
         int steps = Math.max(1, Mth.ceil(length * 2.0));

         for (int i = 0; i <= steps; i++) {
            double t = (double)i / (double)steps;
            Vec3 sample = start.add(delta.scale(t));
            BlockPos pos = BlockPos.containing(sample);
            long key = pos.asLong();
            Long last = state.bonemealThrottle.get(key);
            if ((last == null || gameTime - last >= 5L) && tryBonemeal(level, pos)) {
               state.bonemealThrottle.put(key, gameTime);
            }
         }
      }
   }

   private static boolean tryBonemeal(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (state.getBlock() instanceof BonemealableBlock growable) {
         if (!growable.isValidBonemealTarget(level, pos, state, false)) {
            return false;
         } else if (!growable.isBonemealSuccess(level, level.random, pos, state)) {
            return false;
         } else {
            growable.performBonemeal(level, level.random, pos, state);
            level.levelEvent(1505, pos, 0);
            return true;
         }
      } else {
         return false;
      }
   }

   private static Vec3 rotateToward(Vec3 current, Vec3 target, double maxRadians) {
      if (current.lengthSqr() < 1.0E-6) {
         return target;
      } else if (target.lengthSqr() < 1.0E-6) {
         return current.normalize();
      } else {
         Vec3 a = current.normalize();
         Vec3 b = target.normalize();
         double dot = Mth.clamp(a.dot(b), -1.0, 1.0);
         double angle = Math.acos(dot);
         if (angle <= maxRadians) {
            return b;
         } else {
            double t = maxRadians / angle;
            return a.lerp(b, t).normalize();
         }
      }
   }

   private static final class ServerState {
      private Vec3 currentBeamDir = new Vec3(0.0, 0.0, 1.0);
      private int attackCooldown;
      private int attackWindupTicks;
      private int attackTicksRemaining;
      private LivingEntity healTarget;
      private LivingEntity trackedAttackTarget;
      private final Deque<Vec3> targetEyeHistory = new ArrayDeque<>();
      private final Map<Long, Long> bonemealThrottle = new HashMap<>();

      private ServerState(BurgeoningEntity entity) {
         this.attackCooldown = 80 + entity.getRandom().nextInt(41);
         Vec3 look = entity.getLookAngle();
         if (look.lengthSqr() > 1.0E-6) {
            this.currentBeamDir = look.normalize();
         }
      }
   }
}
