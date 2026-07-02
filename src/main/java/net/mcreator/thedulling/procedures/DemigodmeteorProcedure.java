package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.entity.DemigodEntity;
import net.minecraft.world.entity.Entity;

public class DemigodmeteorProcedure {
   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity instanceof DemigodEntity) {
            ((DemigodEntity)entity).setAnimation("meteor");
         }
      }
   }
}
