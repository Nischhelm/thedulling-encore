package net.mcreator.thedulling.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.mcreator.thedulling.network.EndingBeamPackets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class EndingBeamManager {
   public static final double RANGE = 32.0;
   public static final double HIT_RADIUS = 0.45;
   public static final int DURATION_TICKS = 8;
   public static final int INTRO_TICKS = 3;
   public static final int FADE_TICKS = 3;
   public static final float THICKNESS = 0.22F;
   public static final float DAMAGE = 10.0F;

   public static void fire(ServerLevel level, LivingEntity owner, Vec3 origin, Vec3 direction) {
      Vec3 dir = direction.normalize();
      Vec3 end = origin.add(dir.scale(32.0));

      for (LivingEntity target : findPiercingHits(level, owner, origin, end)) {
         target.hurt(owner.damageSources().indirectMagic(owner, owner), 10.0F);
         clearPositiveEffects(target);
      }

      EndingBeamPackets.send(level, origin, dir, 32.0, 8, 3, 3, 0.22F);
   }

   private static List<LivingEntity> findPiercingHits(ServerLevel level, LivingEntity owner, Vec3 start, Vec3 end) {
      AABB sweep = new AABB(start, end).inflate(0.45);
      List<EndingBeamManager.HitEntry> hits = new ArrayList<>();

      for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, sweep, e -> e.isAlive() && e != owner)) {
         Optional<Vec3> clip = target.getBoundingBox().inflate(0.35).clip(start, end);
         if (clip.isPresent()) {
            hits.add(new EndingBeamManager.HitEntry(target, start.distanceToSqr(clip.get())));
         }
      }

      hits.sort(Comparator.comparingDouble(h -> h.distanceSqr));
      List<LivingEntity> ordered = new ArrayList<>();

      for (EndingBeamManager.HitEntry entry : hits) {
         ordered.add(entry.entity);
      }

      return ordered;
   }

   private static void clearPositiveEffects(LivingEntity target) {
      for (MobEffectInstance instance : new ArrayList<>(target.getActiveEffects())) {
         if (instance.getEffect().getCategory() == MobEffectCategory.BENEFICIAL) {
            target.removeEffect(instance.getEffect());
         }
      }
   }

   private static final class HitEntry {
      final LivingEntity entity;
      final double distanceSqr;

      HitEntry(LivingEntity entity, double distanceSqr) {
         this.entity = entity;
         this.distanceSqr = distanceSqr;
      }
   }
}
