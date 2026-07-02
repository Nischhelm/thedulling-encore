package net.mcreator.thedulling.init;

import net.mcreator.thedulling.fluid.types.DullgelFluidType;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries.Keys;

public class ThedullingModFluidTypes {
   public static final DeferredRegister<FluidType> REGISTRY = DeferredRegister.create(Keys.FLUID_TYPES, "thedulling");
   public static final RegistryObject<FluidType> DULLGEL_TYPE = REGISTRY.register("dullgel", () -> new DullgelFluidType());
}
