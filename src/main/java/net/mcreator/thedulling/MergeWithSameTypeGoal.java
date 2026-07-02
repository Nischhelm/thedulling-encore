package net.mcreator.thedulling;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.mcreator.thedulling.init.ThedullingModSounds;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class MergeWithSameTypeGoal<T extends Mob & IMergeSizeEntity> extends Goal {
   private static final String KEY_LOCK = "thedulling_merge_lock";
   private static final String KEY_PARTNER = "thedulling_merge_partner";
   private static final String KEY_COOLDOWN = "thedulling_merge_cooldown";
   private final T self;
   private final double speed;
   private Mob partner;
   private int nextScanTick = 0;
   private static final int SCAN_INTERVAL_TICKS = 20;
   private static final int MERGE_COOLDOWN_TICKS = 60;
   private static final double MAX_SCAN_RADIUS_XZ = 32.0;
   private static final double SCAN_RADIUS_Y = 8.0;
   private static final double CONTACT_EPSILON = 0.08;
   private static final double CLOSE_SHOVE_EXTRA_RANGE = 0.75;
   private static final double CLOSE_SHOVE_STRENGTH = 0.08;
   private static final double CLOSE_SHOVE_VERTICAL_FACTOR = 0.25;
   private static final double PARTICLE_RADIUS = 2.0;
   private static final int PARTICLE_COUNT = 10;

   public MergeWithSameTypeGoal(T self, double speed) {
      this.self = self;
      this.speed = speed;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean canUse() {
      if (this.self.level().isClientSide) {
         return false;
      } else if (this.self.getTarget() != null) {
         return false;
      } else {
         int cd = this.self.getPersistentData().getInt("thedulling_merge_cooldown");
         if (cd > 0) {
            this.self.getPersistentData().putInt("thedulling_merge_cooldown", cd - 1);
            return false;
         } else if (!isLocked(this.self)) {
            if (this.self.tickCount < this.nextScanTick) {
               return false;
            } else {
               this.nextScanTick = this.self.tickCount + 20;
               Mob found = this.findPartner();
               if (found == null) {
                  return false;
               } else if (this.self.getUUID().compareTo(found.getUUID()) > 0) {
                  return false;
               } else {
                  lockPair(this.self, found);
                  this.partner = found;
                  return true;
               }
            }
         } else {
            this.partner = this.getLockedPartner(this.self);
            return this.partner != null && this.partner.isAlive() && this.partner.level() == this.self.level();
         }
      }
   }

   public boolean canContinueToUse() {
      if (this.self.level().isClientSide) {
         return false;
      } else if (this.self.getTarget() != null) {
         this.abortMerge();
         return false;
      } else if (!isLocked(this.self)) {
         return false;
      } else {
         this.partner = this.getLockedPartner(this.self);
         if (this.partner == null || !this.partner.isAlive() || this.partner.level() != this.self.level()) {
            this.abortMerge();
            return false;
         } else if (this.partner.getTarget() != null) {
            this.abortMerge();
            return false;
         } else if (this.partner instanceof IMergeSizeEntity otherMerge) {
            if (otherMerge.getMergeSizePoints() != this.self.getMergeSizePoints()) {
               this.abortMerge();
               return false;
            } else {
               return true;
            }
         } else {
            this.abortMerge();
            return false;
         }
      }
   }

   public void start() {
   }

   public void tick() {
      if (this.partner != null) {
         this.self.getLookControl().setLookAt(this.partner, 30.0F, 30.0F);
         this.partner.getLookControl().setLookAt(this.self, 30.0F, 30.0F);
         this.self.getNavigation().moveTo(this.partner, this.speed);
         this.partner.getNavigation().moveTo(this.self, this.speed);
         this.forceCloseContact();
         if (this.hasMergeContact() && this.self.getUUID().compareTo(this.partner.getUUID()) < 0) {
            this.doMerge();
         }
      }
   }

   public void stop() {
      if (!this.self.level().isClientSide && isLocked(this.self)) {
         this.abortMerge();
      }
   }

   private Mob findPartner() {
      Level level = this.self.level();
      double follow = this.self.getAttributeValue(Attributes.FOLLOW_RANGE);
      double rXZ = Math.min(follow, 32.0);
      AABB box = this.self.getBoundingBox().inflate(rXZ, 8.0, rXZ);
      int myPoints = this.self.getMergeSizePoints();
      List<Mob> candidates = level.getEntitiesOfClass(
         Mob.class,
         box,
         e -> {
            if (e != this.self
               && e.isAlive()
               && e.getType() == this.self.getType()
               && e.getTarget() == null
               && !isLocked(e)
               && e instanceof IMergeSizeEntity ms
               && ms.getMergeSizePoints() == myPoints) {
               return true;
            }

            return false;
         }
      );
      Mob best = null;
      double bestDist = Double.MAX_VALUE;

      for (Mob m : candidates) {
         double d = this.self.distanceToSqr(m);
         if (d < bestDist) {
            bestDist = d;
            best = m;
         }
      }

      return best;
   }

   private boolean hasMergeContact() {
      return this.partner == null ? false : this.self.getBoundingBox().inflate(0.08).intersects(this.partner.getBoundingBox().inflate(0.08));
   }

   private void forceCloseContact() {
      if (this.partner != null) {
         double sx = this.self.getX();
         double sy = this.self.getY() + (double)this.self.getBbHeight() * 0.5;
         double sz = this.self.getZ();
         double px = this.partner.getX();
         double py = this.partner.getY() + (double)this.partner.getBbHeight() * 0.5;
         double pz = this.partner.getZ();
         double dx = px - sx;
         double dy = py - sy;
         double dz = pz - sz;
         double distSqr = dx * dx + dy * dy + dz * dz;
         if (!(distSqr < 1.0E-8)) {
            double ra = (double)this.self.getBbWidth() * 0.5;
            double rb = (double)this.partner.getBbWidth() * 0.5;
            double shoveRange = ra + rb + 0.75;
            if (!(distSqr > shoveRange * shoveRange)) {
               if (!this.hasMergeContact()) {
                  double dist = Math.sqrt(distSqr);
                  double nx = dx / dist;
                  double ny = dy / dist;
                  double nz = dz / dist;
                  this.self.setDeltaMovement(this.self.getDeltaMovement().add(nx * 0.08, ny * 0.08 * 0.25, nz * 0.08));
                  this.partner.setDeltaMovement(this.partner.getDeltaMovement().add(-nx * 0.08, -ny * 0.08 * 0.25, -nz * 0.08));
                  this.self.hasImpulse = true;
                  this.partner.hasImpulse = true;
               }
            }
         }
      }
   }

   private void doMerge() {
      if (this.self.level() instanceof ServerLevel sl) {
         if (this.partner != null && this.partner.isAlive()) {
            if (this.partner instanceof IMergeSizeEntity pMerge) {
               int var12 = this.self.getMergeSizePoints();
               if (pMerge.getMergeSizePoints() != var12) {
                  this.abortMerge();
               } else {
                  double mx = (this.self.getX() + this.partner.getX()) * 0.5;
                  double my = Math.max(this.self.getY(), this.partner.getY());
                  double mz = (this.self.getZ() + this.partner.getZ()) * 0.5;
                  Mob newMob = this.createMergeResult(sl, var12, mx, my, mz);
                  if (newMob == null) {
                     this.abortMerge();
                  } else {
                     this.playMergeEffects(sl, mx, my, mz);
                     sl.addFreshEntity(newMob);
                     clearLock(this.self);
                     clearLock(this.partner);
                     this.self.discard();
                     this.partner.discard();
                  }
               }
            }
         }
      }
   }

   private Mob createMergeResult(ServerLevel sl, int oldPoints, double x, double y, double z) {
      EntityType<?> resultType = this.self.getType();
      boolean specialDefaultSize = false;
      if (this.self.getType() == ThedullingModEntities.SHAMBLING.get()) {
         resultType = (EntityType<?>)ThedullingModEntities.SHAMBLER.get();
         specialDefaultSize = true;
      } else if (this.self.getType() == ThedullingModEntities.DULLHOVER.get()) {
         resultType = (EntityType<?>)ThedullingModEntities.APOSTLE.get();
         specialDefaultSize = true;
      }

      if (resultType.create(sl) instanceof Mob newMob) {
         newMob.moveTo(x, y, z, this.self.getYRot(), this.self.getXRot());
         if (specialDefaultSize) {
            if (newMob instanceof IMergeSizeEntity newMerge) {
               newMerge.setMergeSizePoints(0);
               newMerge.onMergeSizeChanged();
            }
         } else {
            if (!(newMob instanceof IMergeSizeEntity newMerge)) {
               return null;
            }

            newMerge.setMergeSizePoints(oldPoints + 1);
            newMerge.onMergeSizeChanged();
         }

         newMob.setHealth(newMob.getMaxHealth());
         return newMob;
      } else {
         return null;
      }
   }

   private void playMergeEffects(ServerLevel sl, double x, double y, double z) {
      sl.playSound(null, x, y, z, (SoundEvent)ThedullingModSounds.MERGE.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
      double waveY = y + (double)Math.max(this.self.getBbHeight(), this.partner != null ? this.partner.getBbHeight() : this.self.getBbHeight()) * 0.5;
      VfxWaveManager.startAirWave(sl, new Vec3(x, waveY, z), 12.0, 40);
      ParticleOptions eye = (ParticleOptions)ThedullingModParticleTypes.EYE.get();

      for (int i = 0; i < 10; i++) {
         double ox = (sl.random.nextDouble() * 2.0 - 1.0) * 2.0;
         double oz = (sl.random.nextDouble() * 2.0 - 1.0) * 2.0;
         double oy = sl.random.nextDouble() * 0.5;
         sl.sendParticles(eye, x + ox, y + 0.2 + oy, z + oz, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }

   private void abortMerge() {
      if (this.partner != null) {
         clearLock(this.partner);
         this.partner.getPersistentData().putInt("thedulling_merge_cooldown", 60);
      }

      clearLock(this.self);
      this.self.getPersistentData().putInt("thedulling_merge_cooldown", 60);
      this.partner = null;
   }

   private static boolean isLocked(Mob m) {
      return m.getPersistentData().getBoolean("thedulling_merge_lock");
   }

   private static void lockPair(Mob a, Mob b) {
      a.getPersistentData().putBoolean("thedulling_merge_lock", true);
      b.getPersistentData().putBoolean("thedulling_merge_lock", true);
      a.getPersistentData().putString("thedulling_merge_partner", b.getUUID().toString());
      b.getPersistentData().putString("thedulling_merge_partner", a.getUUID().toString());
   }

   private static void clearLock(Mob m) {
      m.getPersistentData().remove("thedulling_merge_lock");
      m.getPersistentData().remove("thedulling_merge_partner");
   }

   private Mob getLockedPartner(Mob me) {
      String s = me.getPersistentData().getString("thedulling_merge_partner");
      if (s != null && !s.isEmpty()) {
         try {
            UUID id = UUID.fromString(s);
            if (me.level() instanceof ServerLevel sl) {
               return sl.getEntity(id) instanceof Mob m ? m : null;
            } else {
               return null;
            }
         } catch (Exception var7) {
            return null;
         }
      } else {
         return null;
      }
   }
}
