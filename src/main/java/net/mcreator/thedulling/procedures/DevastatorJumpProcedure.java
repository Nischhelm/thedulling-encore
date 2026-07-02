package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.entity.DevastatorEntity;
import net.minecraft.world.entity.Entity;

public class DevastatorJumpProcedure {
   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity instanceof DevastatorEntity) {
            ((DevastatorEntity)entity).setAnimation("shockwave");
         }
      }
   }
}
