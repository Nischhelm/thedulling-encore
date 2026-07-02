package net.mcreator.thedulling.procedures;

import net.minecraft.world.entity.Entity;

public class DullshotProjectileHitsBlockProcedure {
   public static void execute(Entity immediatesourceentity) {
      if (immediatesourceentity != null) {
         if (!immediatesourceentity.level().isClientSide()) {
            immediatesourceentity.discard();
         }
      }
   }
}
