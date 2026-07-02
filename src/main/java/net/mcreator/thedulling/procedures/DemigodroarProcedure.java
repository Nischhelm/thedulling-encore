package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.entity.DemigodEntity;
import net.minecraft.world.entity.Entity;

public class DemigodroarProcedure {
   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity instanceof DemigodEntity) {
            ((DemigodEntity)entity).setAnimation("roar");
         }
      }
   }
}
