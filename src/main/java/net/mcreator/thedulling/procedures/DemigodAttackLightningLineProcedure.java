package net.mcreator.thedulling.procedures;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public class DemigodAttackLightningLineProcedure {
   private static final String K_DX = "dg_a6_dx";
   private static final String K_DZ = "dg_a6_dz";

   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity.level() instanceof ServerLevel sLevel) {
            CompoundTag pd = entity.getPersistentData();
            int t = pd.getInt("dg_attack_t");
            if (t == 0) {
               double tx = pd.getDouble("dg_ltx");
               double tz = pd.getDouble("dg_ltz");
               Vec3 dir = new Vec3(tx - entity.getX(), 0.0, tz - entity.getZ());
               if (dir.lengthSqr() < 1.0E-4) {
                  dir = new Vec3(entity.getLookAngle().x, 0.0, entity.getLookAngle().z);
               }

               dir = dir.normalize();
               pd.putDouble("dg_a6_dx", dir.x);
               pd.putDouble("dg_a6_dz", dir.z);
            }

            if (t >= 10) {
               int i = t - 10 + 1;
               if (i >= 1 && i <= 15) {
                  double dx = pd.getDouble("dg_a6_dx");
                  double dz = pd.getDouble("dg_a6_dz");
                  double x = entity.getX() + dx * (double)i;
                  double z = entity.getZ() + dz * (double)i;
                  BlockPos ground = sLevel.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0.0, z));
                  LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(sLevel);
                  if (bolt != null) {
                     bolt.moveTo((double)ground.getX() + 1.0, (double)ground.getY(), (double)ground.getZ() + 1.0);
                     sLevel.addFreshEntity(bolt);
                  }
               }

               if (t >= 24) {
                  pd.putInt("dg_attack", 0);
                  pd.putInt("dg_last_attack", 6);
               }
            }
         }
      }
   }
}
