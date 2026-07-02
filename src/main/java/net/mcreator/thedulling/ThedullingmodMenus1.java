package net.mcreator.thedulling;

import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ThedullingmodMenus1 {
   public static final DeferredRegister<MenuType<?>> REGISTRY = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "thedulling");
   public static final RegistryObject<MenuType<GorelickMenu>> GORELICK = REGISTRY.register("gorelick_menu", () -> IForgeMenuType.create(GorelickMenu::new));
   public static final RegistryObject<MenuType<GorelickMenu>> GORELICK_MENU = GORELICK;

   public static void register(IEventBus bus) {
      REGISTRY.register(bus);
   }
}
