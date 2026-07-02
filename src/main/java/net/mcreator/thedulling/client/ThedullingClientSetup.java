package net.mcreator.thedulling.client;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class ThedullingClientSetup {
   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> ItemBlockRenderTypes.setRenderLayer((Block)ThedullingModBlocks.DULLFIRE.get(), RenderType.cutout()));
   }
}
