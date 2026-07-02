package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.entity.ProtectorEntity;
import net.minecraft.world.entity.Entity;

public class ProtectorOnInitialEntitySpawnProcedure {
   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity instanceof ProtectorEntity) {
            ((ProtectorEntity)entity).setAnimation("spawn");
         }
      }
   }
}
