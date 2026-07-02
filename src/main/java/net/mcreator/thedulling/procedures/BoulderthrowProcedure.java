package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.entity.ShatteredTitanEntity;
import net.minecraft.world.entity.Entity;

public class BoulderthrowProcedure {
   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity instanceof ShatteredTitanEntity) {
            ((ShatteredTitanEntity)entity).setAnimation("boulderthrowattack");
         }
      }
   }
}
