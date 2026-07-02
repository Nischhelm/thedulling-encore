package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.ColossusEntity;
import net.mcreator.thedulling.world.ColossusLaserManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

public class SpecialBeam implements IColossusSpecial {
   private Vec3 lockPos;
   private int beamTick;
   private boolean beamStarted;
   private double beamRange;

   @Override
   public int id() {
      return 1;
   }

   @Override
   public int durationTicks(ColossusEntity col) {
      return 40;
   }

   @Override
   public void start(ColossusEntity col, LivingEntity target) {
      col.disableIdleGoals();
      col.hardStop();
      this.beamTick = 0;
      this.beamStarted = false;
      this.beamRange = col.getAttributeValue(Attributes.FOLLOW_RANGE);
      Vec3 baseOrigin = col.position().add(this.getHeadBaseOffset(col));
      if (target != null && target.isAlive() && !target.isRemoved()) {
         this.lockPos = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
      } else {
         this.lockPos = baseOrigin.add(col.getLookAngle().scale(this.beamRange));
      }
   }

   @Override
   public boolean tick(ColossusEntity col) {
      col.hardStop();
      float progress = this.durationTicks(col) <= 1 ? 1.0F : (float)this.beamTick / (float)(this.durationTicks(col) - 1);
      progress = Mth.clamp(progress, 0.0F, 1.0F);
      Vec3 baseOrigin = col.position().add(this.getHeadBaseOffset(col));
      Vec3 initialDir = ColossusLaserManager.computeSweepDirection(baseOrigin, this.lockPos, progress, col.getLookAngle());
      Vec3 beamOffset = this.getBeamOffsetForDirection(col, initialDir);
      Vec3 beamOrigin = col.position().add(beamOffset);
      Vec3 sweepDir = ColossusLaserManager.computeSweepDirection(beamOrigin, this.lockPos, progress, initialDir);
      Vec3 lookPoint = beamOrigin.add(sweepDir.scale(this.beamRange));
      float lookYaw = (float)(Mth.atan2(sweepDir.z, sweepDir.x) * (180.0 / Math.PI)) - 90.0F;
      float lookPitch = (float)(-(Mth.atan2(sweepDir.y, Math.sqrt(sweepDir.x * sweepDir.x + sweepDir.z * sweepDir.z)) * (180.0 / Math.PI)));
      col.forceLook(lookYaw, lookPitch, lookPoint);
      if (col.level() instanceof ServerLevel serverLevel && !this.beamStarted) {
         this.beamStarted = true;
         ColossusLaserManager.start(serverLevel, col, beamOffset, this.lockPos, this.durationTicks(col), this.beamRange);
      }

      this.beamTick++;
      return false;
   }

   @Override
   public void finish(ColossusEntity col) {
      this.lockPos = null;
      this.beamTick = 0;
      this.beamStarted = false;
      this.beamRange = 0.0;
      col.enableIdleGoals();
   }

   private Vec3 getHeadBaseOffset(ColossusEntity col) {
      return new Vec3(0.0, (double)col.getEyeHeight() * 0.92, 0.0);
   }

   private Vec3 getBeamOffsetForDirection(ColossusEntity col, Vec3 dir) {
      Vec3 flat = new Vec3(dir.x, 0.0, dir.z);
      if (flat.lengthSqr() < 1.0E-8) {
         flat = new Vec3(0.0, 0.0, 1.0);
      } else {
         flat = flat.normalize();
      }

      Vec3 horizontalForwardOffset = flat.scale(-1.0);
      return this.getHeadBaseOffset(col).add(horizontalForwardOffset);
   }
}
