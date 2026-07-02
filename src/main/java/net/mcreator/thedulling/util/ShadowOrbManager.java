package net.mcreator.thedulling.util;

import net.mcreator.thedulling.entity.ShadowOrbEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class ShadowOrbManager {
   private ShadowOrbManager() {
   }

   public static ShadowOrbEntity start(ServerLevel level, Vec3 pos, @Nullable Entity owner) {
      ShadowOrbEntity orb = new ShadowOrbEntity((EntityType<? extends ShadowOrbEntity>)ThedullingModEntities.SHADOW_ORB.get(), level);
      orb.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
      orb.setOwnerEntity(owner);
      orb.setMaxRadius(1.85F);
      orb.setLifetimeTicks(200);
      orb.setExplosionTicks(12);
      orb.setExplosionRadius(12.0F);
      level.addFreshEntity(orb);
      return orb;
   }
}
