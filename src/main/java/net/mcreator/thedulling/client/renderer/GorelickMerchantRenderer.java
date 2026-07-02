package net.mcreator.thedulling.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;

public class GorelickMerchantRenderer extends GorelickRenderer {
   public GorelickMerchantRenderer(Context renderManager) {
      super(renderManager);
      this.shadowRadius = 1.0F;
   }
}
