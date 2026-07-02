package net.mcreator.thedulling.util;

import net.mcreator.thedulling.entity.RadiationFieldEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

public final class RadiationFieldManager {
   private RadiationFieldManager() {
   }

   public static RadiationFieldEntity start(ServerLevel level, Vec3 pos) {
      return start(level, pos, 4.5F, 400);
   }

   public static RadiationFieldEntity start(ServerLevel level, Vec3 pos, float radius, int durationTicks) {
      RadiationFieldEntity field = new RadiationFieldEntity((EntityType<? extends RadiationFieldEntity>)ThedullingModEntities.RADIATION_FIELD.get(), level);
      field.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
      field.setMaxRadius(radius);
      field.setLifetimeTicks(durationTicks);
      level.addFreshEntity(field);
      return field;
   }
}
