package net.mcreator.thedulling;

import java.util.Arrays;
import net.mcreator.thedulling.entity.SkycallerEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class SkycallerCastBeamRainAttack implements SkycallerAttackManager.SkycallerAttack {
   private static final String ID = "cast_beam_rain";
   private static final int ATTACK_DURATION_TICKS = 60;
   private static final int TELEGRAPH_DELAY_TICKS = 10;
   private static final int[] TELEGRAPH_TICKS = new int[]{0, 20, 40};
   private static final int[] BEAM_TICKS = new int[]{TELEGRAPH_TICKS[0] + 10, TELEGRAPH_TICKS[1] + 10, TELEGRAPH_TICKS[2] + 10};
   private static final float RING_RADIUS = 3.0F;
   private static final float BEAM_RADIUS = 3.0F;
   private static final int BEAM_DURATION_TICKS = 100;
   private static final int RING_POINTS = 12;
   private final SkycallerEntity mob;
   private final Vec3[] lockedPositions = new Vec3[3];
   private int tick;

   public SkycallerCastBeamRainAttack(SkycallerEntity mob) {
      this.mob = mob;
   }

   @Override
   public String getId() {
      return "cast_beam_rain";
   }

   @Override
   public void start() {
      this.tick = 0;
      Arrays.fill(this.lockedPositions, null);
      this.mob.setIdleAnimationName("castingidle");
   }

   @Override
   public void tick() {
      if (this.mob.level() instanceof ServerLevel level) {
         for (int var4 = 0; var4 < TELEGRAPH_TICKS.length; var4++) {
            if (this.tick == TELEGRAPH_TICKS[var4]) {
               Vec3 locked = this.captureTargetFeetPosition();
               this.lockedPositions[var4] = locked;
               this.spawnSparseRing(level, locked);
            }
         }

         for (int i = 0; i < BEAM_TICKS.length; i++) {
            if (this.tick == BEAM_TICKS[i] && this.lockedPositions[i] != null) {
               Vec3 pos = this.lockedPositions[i];
               AngelicBeamManager.trigger(level, pos.x, pos.y, pos.z, 100, 3.0F);
            }
         }

         this.tick++;
      } else {
         this.tick++;
      }
   }

   @Override
   public void stop() {
      this.mob.resetIdleAnimationName();
   }

   @Override
   public boolean isFinished() {
      return this.tick >= 60;
   }

   private Vec3 captureTargetFeetPosition() {
      LivingEntity target = this.mob.getTarget();
      return target == null ? this.mob.position() : new Vec3(target.getX(), target.getY(), target.getZ());
   }

   private void spawnSparseRing(ServerLevel level, Vec3 center) {
      for (int i = 0; i < 12; i++) {
         double angle = (Math.PI * 2) * (double)i / 12.0;
         double px = center.x + Math.cos(angle) * 3.0;
         double pz = center.z + Math.sin(angle) * 3.0;
         level.sendParticles(ParticleTypes.END_ROD, px, center.y + 0.12, pz, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }
}
