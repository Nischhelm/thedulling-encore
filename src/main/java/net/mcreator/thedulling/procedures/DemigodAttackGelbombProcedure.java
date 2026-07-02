package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.entity.HypernovaCoreEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

public class DemigodAttackGelbombProcedure {
   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity.level() instanceof ServerLevel sLevel) {
            CompoundTag pd = entity.getPersistentData();
            int t = pd.getInt("dg_attack_t");
            if (t == 10) {
               double tx = pd.getDouble("dg_ltx");
               double ty = pd.getDouble("dg_lty");
               double tz = pd.getDouble("dg_ltz");
               HypernovaCoreEntity core = (HypernovaCoreEntity)((EntityType)ThedullingModEntities.HYPERNOVA_CORE.get()).create(sLevel);
               if (core != null) {
                  core.moveTo(entity.getX(), entity.getEyeY() - 0.5, entity.getZ(), entity.getYRot(), entity.getXRot());
                  core.setOwner(entity);
                  Vec3 dir = new Vec3(tx - core.getX(), ty + 0.8 - core.getY(), tz - core.getZ());
                  if (dir.lengthSqr() < 1.0E-4) {
                     dir = entity.getLookAngle();
                  }

                  dir = dir.normalize();
                  core.setLaunchVelocity(dir.scale(0.35));
                  sLevel.addFreshEntity(core);
               }

               pd.putInt("dg_attack", 0);
               pd.putInt("dg_last_attack", 3);
            }
         }
      }
   }
}
