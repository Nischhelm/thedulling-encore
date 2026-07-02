package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public class DemigodAttackSprayProcedure {
   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity.level() instanceof ServerLevel sLevel) {
            RandomSource var19 = sLevel.getRandom();
            CompoundTag pd = entity.getPersistentData();
            int t = pd.getInt("dg_attack_t");
            if (t <= 59) {
               double tx = pd.getDouble("dg_ltx");
               double ty = pd.getDouble("dg_lty");
               double tz = pd.getDouble("dg_ltz");
               Vec3 base = new Vec3(tx - entity.getX(), ty + 1.0 - entity.getEyeY(), tz - entity.getZ());
               if (base.lengthSqr() < 1.0E-4) {
                  base = entity.getLookAngle();
               }

               base = base.normalize();
               int perTick = 1;

               for (int i = 0; i < perTick; i++) {
                  int pick = var19.nextInt(7);

                  EntityType<?> type = switch (pick) {
                     case 0 -> (EntityType)ThedullingModEntities.DARK_ENERGY_PROJECTILE.get();
                     case 1 -> (EntityType)ThedullingModEntities.VENOM_SPIKE.get();
                     case 2 -> (EntityType)ThedullingModEntities.TORTURED_SOUL.get();
                     case 3 -> (EntityType)ThedullingModEntities.FROSTSHOT.get();
                     case 4 -> (EntityType)ThedullingModEntities.ICE_BOULDER.get();
                     case 5 -> (EntityType)ThedullingModEntities.DULLSTONE_BOULDER.get();
                     default -> (EntityType)ThedullingModEntities.MAGMA_BOULDER.get();
                  };
                  if (type.create(sLevel) instanceof Projectile proj) {
                     proj.setOwner(entity);
                     proj.moveTo(entity.getX(), entity.getEyeY() - 0.5, entity.getZ(), entity.getYRot(), entity.getXRot());
                     Vec3 dir = base.add(var19.nextGaussian() * 0.6, var19.nextGaussian() * 0.35, var19.nextGaussian() * 0.6).normalize();
                     proj.shoot(dir.x, dir.y, dir.z, 2.2F, 22.0F);
                     sLevel.addFreshEntity(proj);
                  }
               }
            } else {
               pd.putInt("dg_attack", 0);
               pd.putInt("dg_last_attack", 4);
            }
         }
      }
   }
}
