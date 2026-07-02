package net.mcreator.thedulling.init;

import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ThedullingModPaintings {
   public static final DeferredRegister<PaintingVariant> REGISTRY = DeferredRegister.create(ForgeRegistries.PAINTING_VARIANTS, "thedulling");
   public static final RegistryObject<PaintingVariant> DULLCITADEL_PAINTING = REGISTRY.register("dullcitadel_painting", () -> new PaintingVariant(32, 32));
   public static final RegistryObject<PaintingVariant> SIXSEVEN = REGISTRY.register("sixseven", () -> new PaintingVariant(32, 32));
   public static final RegistryObject<PaintingVariant> PHAY = REGISTRY.register("phay", () -> new PaintingVariant(64, 64));
}
