package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.ShockwaveManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public class DemigodAttackTeleportBoomProcedure {
   private static final String K_X = "dg_a7_x";
   private static final String K_Y = "dg_a7_y";
   private static final String K_Z = "dg_a7_z";
   private static final int SHOCKWAVE_DURATION = 100;
   private static final float SHOCKWAVE_RADIUS = 64.0F;
   private static final float SHOCKWAVE_DAMAGE = 40.0F;
   private static final int SHOCKWAVE_COLOR = 49151;

   private static float normalizeDeg(float deg) {
      float out = deg % 360.0F;
      if (out < 0.0F) {
         out += 360.0F;
      }

      return out;
   }

   private static float rotationToward(Entity entity, double tx, double tz) {
      double dx = tx - entity.getX();
      double dz = tz - entity.getZ();
      if (dx * dx + dz * dz < 1.0E-6) {
         Vec3 look = entity.getLookAngle();
         dx = look.x;
         dz = look.z;
      }

      return normalizeDeg((float)Math.toDegrees(Math.atan2(dx, -dz)));
   }

   private static void startTeleportTelegraphShockwave(ServerLevel level, Entity entity, double tx, double tz) {
      float rotation = rotationToward(entity, tx, tz);
      ShockwaveManager.start(
         level,
         entity.position(),
         new ShockwaveManager.Settings()
            .torusMaxRadius(64.0F)
            .ringThickness(9.0F)
            .torusExpandTicks(100)
            .damage(40.0F)
            .angleDeg(180.0F)
            .rotationDeg(rotation)
            .outerColor(49151)
      );
   }

   private static void startPostTeleportShockwave(ServerLevel level, Entity entity) {
      ShockwaveManager.start(
         level,
         entity.position(),
         new ShockwaveManager.Settings()
            .torusMaxRadius(64.0F)
            .ringThickness(4.0F)
            .torusExpandTicks(100)
            .damage(40.0F)
            .angleDeg(0.0F)
            .rotationDeg(0.0F)
            .outerColor(49151)
      );
   }

   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity.level() instanceof ServerLevel sLevel) {
            CompoundTag pd = entity.getPersistentData();
            int t = pd.getInt("dg_attack_t");
            if (t == 0) {
               double tx = pd.getDouble("dg_ltx");
               double ty = pd.getDouble("dg_lty");
               double tz = pd.getDouble("dg_ltz");
               pd.putDouble("dg_a7_x", tx);
               pd.putDouble("dg_a7_y", ty);
               pd.putDouble("dg_a7_z", tz);
               startTeleportTelegraphShockwave(sLevel, entity, tx, tz);
            }

            double cx = pd.getDouble("dg_a7_x");
            double cy = pd.getDouble("dg_a7_y");
            double cz = pd.getDouble("dg_a7_z");
            if (t <= 10) {
               double radius = 6.0;
               int points = 18;

               for (int i = 0; i < points; i++) {
                  double ang = (Math.PI * 2) * ((double)i / (double)points);
                  double px = cx + Math.cos(ang) * radius;
                  double pz = cz + Math.sin(ang) * radius;
                  double py = cy + 0.25;
                  sLevel.sendParticles(ParticleTypes.END_ROD, px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
               }
            } else if (t == 60) {
               BlockPos ground = sLevel.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(cx, 0.0, cz));
               double safeY = Math.max(cy, (double)ground.getY() + 1.0);
               entity.teleportTo(cx + 0.5, safeY, cz + 0.5);
               sLevel.playSound(null, entity.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 5.0F, 0.5F);
               sLevel.explode(entity, entity.getX(), entity.getY(), entity.getZ(), 10.0F, false, ExplosionInteraction.MOB);
               startPostTeleportShockwave(sLevel, entity);
            } else {
               if (t == 65 || t == 70) {
                  startPostTeleportShockwave(sLevel, entity);
               }

               if (t >= 70) {
                  pd.putInt("dg_attack", 0);
                  pd.putInt("dg_last_attack", 7);
               }
            }
         }
      }
   }
}
