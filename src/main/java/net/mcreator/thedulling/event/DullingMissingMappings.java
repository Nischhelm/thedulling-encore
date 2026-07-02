package net.mcreator.thedulling.event;

import net.mcreator.thedulling.ThedullingmodMenus1;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.ForgeRegistries.Keys;
import net.minecraftforge.registries.MissingMappingsEvent.Mapping;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DullingMissingMappings {
   private static final ResourceLocation OLD = ResourceLocation.fromNamespaceAndPath("thedulling", "gorelick_menu_old");

   @SubscribeEvent
   public static void onMissingMappings(MissingMappingsEvent event) {
      for (Mapping<MenuType<?>> mapping : event.getMappings(Keys.MENU_TYPES, "thedulling")) {
         if (OLD.equals(mapping.getKey())) {
            mapping.remap((MenuType)ThedullingmodMenus1.GORELICK_MENU.get());
         }
      }
   }
}
