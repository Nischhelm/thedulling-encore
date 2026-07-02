package net.mcreator.thedulling;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class AdapticonDeathAttackScheduler {
   private AdapticonDeathAttackScheduler() {
   }

   public static void schedule(ServerLevel level, Vec3 origin, Entity owner) {
      AdapticonDeathAttackManager.start(level, origin, owner);
   }
}
