package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.entity.ProphetEntity;
import net.minecraft.world.entity.Entity;

public class ProphetChantProcedure {
   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity instanceof ProphetEntity) {
            ((ProphetEntity)entity).setAnimation("chant");
         }
      }
   }
}
