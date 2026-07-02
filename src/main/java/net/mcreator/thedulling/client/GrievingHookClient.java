package net.mcreator.thedulling.client;

import net.mcreator.thedulling.client.renderer.GrievingHookRenderer;
import net.mcreator.thedulling.client.renderer.LegatusTetherRenderer;
import net.mcreator.thedulling.client.renderer.QuasarBombRenderer;
import net.mcreator.thedulling.client.renderer.StainChainRenderer;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class GrievingHookClient {
   @SubscribeEvent
   public static void registerRenderers(RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)ThedullingModEntities.GRIEVING_HOOK.get(), GrievingHookRenderer::new);
      event.registerEntityRenderer((EntityType)ThedullingModEntities.STAIN_CHAIN.get(), StainChainRenderer::new);
      event.registerEntityRenderer((EntityType)ThedullingModEntities.LEGATUS_TETHER.get(), LegatusTetherRenderer::new);
      event.registerEntityRenderer((EntityType)ThedullingModEntities.QUASAR_BOMB.get(), QuasarBombRenderer::new);
   }
}
