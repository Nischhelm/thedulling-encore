package net.mcreator.thedulling.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;

public class GorelickHealerRenderer extends GorelickRenderer {
   public GorelickHealerRenderer(Context renderManager) {
      super(renderManager);
      this.shadowRadius = 1.0F;
   }
}
