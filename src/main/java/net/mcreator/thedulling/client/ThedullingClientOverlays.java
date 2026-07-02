package net.mcreator.thedulling.client;

import net.mcreator.thedulling.ThedullingmodMenus1;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class ThedullingClientOverlays {
   @SubscribeEvent
   public static void registerOverlays(RegisterGuiOverlaysEvent event) {
      event.registerAbove(VanillaGuiOverlay.ARMOR_LEVEL.id(), "cold_bar", ColdBarOverlay.OVERLAY);
   }

   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> MenuScreens.register((MenuType)ThedullingmodMenus1.GORELICK_MENU.get(), ContainerScreen::new));
   }
}
