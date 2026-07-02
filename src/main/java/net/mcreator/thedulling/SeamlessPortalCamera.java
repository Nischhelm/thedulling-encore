package net.mcreator.thedulling;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

public class SeamlessPortalCamera extends Camera {
   public void setupPortalCamera(BlockGetter level, Entity cameraEntity, Vec3 position, float yaw, float pitch, float partialTick) {
      this.setup(level, cameraEntity, false, false, partialTick);
      this.setPosition(position);
      this.setRotation(yaw, pitch);
   }
}
