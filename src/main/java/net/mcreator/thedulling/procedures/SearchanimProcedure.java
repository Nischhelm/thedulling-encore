package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.entity.GorelickEntity;
import net.minecraft.world.entity.Entity;

public class SearchanimProcedure {
   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity instanceof GorelickEntity) {
            ((GorelickEntity)entity).setAnimation("search");
         }
      }
   }
}
