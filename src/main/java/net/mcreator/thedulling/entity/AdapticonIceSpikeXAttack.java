package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.mcreator.thedulling.event.IceSpikeScheduler;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class AdapticonIceSpikeXAttack {
   private static final int HALF_SIZE = 4;

   private AdapticonIceSpikeXAttack() {
   }

   public static void start(TheAdapticonEntity self, ServerLevel level) {
      self.setFlightLoopAnimation("flyingbeam");
      emitTelegraph(self, level);
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level, int t) {
      if (t == 5 || t == 20) {
         emitTelegraph(self, level);
      }

      if (t == 10 || t == 15 || t == 25) {
         queueSpikeWave(self, level);
      }

      if (t >= 35) {
         self.setFlightLoopAnimation("flying");
         AdapticonIceModeController.endCurrentAttack(self);
      }
   }

   private static void emitTelegraph(TheAdapticonEntity self, ServerLevel level) {
      LivingEntity target = self.getTarget();
      if (target != null && target.isAlive()) {
         Integer groundY = findGroundYBelow(level, target.getX(), target.getZ(), target.getBoundingBox().minY - 0.2);
         if (groundY != null) {
            double baseY = (double)groundY.intValue() + 1.05;
            double cx = target.getX();
            double cz = target.getZ();

            for (int d = -4; d <= 4; d++) {
               sendTelegraphParticle(level, cx + (double)d, baseY, cz + (double)d);
               if (d != 0) {
                  sendTelegraphParticle(level, cx + (double)d, baseY, cz - (double)d);
               }
            }
         }
      }
   }

   private static void sendTelegraphParticle(ServerLevel level, double x, double y, double z) {
      level.sendParticles((SimpleParticleType)ThedullingModParticleTypes.FROST_WAVE.get(), x, y, z, 2, 0.0, 0.0, 0.0, 0.0);
   }

   private static void queueSpikeWave(TheAdapticonEntity self, ServerLevel level) {
      LivingEntity target = self.getTarget();
      if (target != null && target.isAlive()) {
         for (AdapticonIceSpikeXAttack.Offset offset : buildXOffsetsSortedInsideOut()) {
            int actualDelay = 5 + offset.ring;
            IceSpikeScheduler.queueTrackedOffset(level, target, offset.dx, offset.dz, self, actualDelay, false);
         }
      }
   }

   private static List<AdapticonIceSpikeXAttack.Offset> buildXOffsetsSortedInsideOut() {
      List<AdapticonIceSpikeXAttack.Offset> offsets = new ArrayList<>();

      for (int d = -4; d <= 4; d++) {
         offsets.add(new AdapticonIceSpikeXAttack.Offset((double)d, (double)d));
         if (d != 0) {
            offsets.add(new AdapticonIceSpikeXAttack.Offset((double)d, (double)(-d)));
         }
      }

      offsets.sort(Comparator.comparingInt(o -> o.ring));
      return offsets;
   }

   private static Integer findGroundYBelow(ServerLevel level, double x, double z, double startY) {
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);
      int yStart = Mth.floor(startY);
      int minY = level.getMinBuildHeight();

      for (int y = yStart; y >= minY; y--) {
         BlockPos pos = new BlockPos(bx, y, bz);
         if (!level.hasChunkAt(pos)) {
            return null;
         }

         BlockState state = level.getBlockState(pos);
         if (!state.isAir() && state.isCollisionShapeFullBlock(level, pos)) {
            return y;
         }
      }

      return null;
   }

   private static final class Offset {
      final double dx;
      final double dz;
      final int ring;

      Offset(double dx, double dz) {
         this.dx = dx;
         this.dz = dz;
         this.ring = (int)Math.round(Math.max(Math.abs(dx), Math.abs(dz)));
      }
   }
}
