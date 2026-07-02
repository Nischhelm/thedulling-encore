package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.ThedullingMod;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelAccessor;

public class ArchitectOnInitialEntitySpawnProcedure {
   public static void execute(LevelAccessor world, Entity entity) {
      if (entity != null) {
         ThedullingMod.queueServerWork(5000, () -> {
            if (entity.isAlive() && entity instanceof LivingEntity _entity) {
               _entity.setHealth(0.0F);
            }
         });
      }
   }
}
