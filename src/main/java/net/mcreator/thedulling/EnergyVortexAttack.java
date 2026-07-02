package net.mcreator.thedulling;

import javax.annotation.Nullable;
import net.mcreator.thedulling.entity.EnergyVortexEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class EnergyVortexAttack {
   private EnergyVortexAttack() {
   }

   public static void spawn(ServerLevel level, Vec3 groundPos, @Nullable LivingEntity owner, int totalLifeTicks, float maxHeight, float maxRadius) {
      EnergyVortexEntity vortex = (EnergyVortexEntity)((EntityType)ThedullingModEntities.ENERGY_VORTEX.get()).create(level);
      if (vortex != null) {
         vortex.moveTo(groundPos.x, groundPos.y, groundPos.z, 0.0F, 0.0F);
         vortex.setup(totalLifeTicks, maxHeight, maxRadius, owner == null ? null : owner.getUUID());
         level.addFreshEntity(vortex);
      }
   }
}
