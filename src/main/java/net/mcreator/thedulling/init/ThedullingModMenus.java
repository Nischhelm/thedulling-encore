package net.mcreator.thedulling.init;

import net.mcreator.thedulling.world.inventory.ReactorUIMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ThedullingModMenus {
   public static final DeferredRegister<MenuType<?>> REGISTRY = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "thedulling");
   public static final RegistryObject<MenuType<ReactorUIMenu>> REACTOR_UI = REGISTRY.register("reactor_ui", () -> IForgeMenuType.create(ReactorUIMenu::new));
}
