package net.mcreator.thedulling.init;

import net.mcreator.thedulling.fluid.DullgelFluid;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ThedullingModFluids {
   public static final DeferredRegister<Fluid> REGISTRY = DeferredRegister.create(ForgeRegistries.FLUIDS, "thedulling");
   public static final RegistryObject<FlowingFluid> DULLGEL = REGISTRY.register("dullgel", () -> new DullgelFluid.Source());
   public static final RegistryObject<FlowingFluid> FLOWING_DULLGEL = REGISTRY.register("flowing_dullgel", () -> new DullgelFluid.Flowing());

   @EventBusSubscriber(
      bus = Bus.MOD,
      value = {Dist.CLIENT}
   )
   public static class FluidsClientSideHandler {
      @SubscribeEvent
      public static void clientSetup(FMLClientSetupEvent event) {
         ItemBlockRenderTypes.setRenderLayer((Fluid)ThedullingModFluids.DULLGEL.get(), RenderType.translucent());
         ItemBlockRenderTypes.setRenderLayer((Fluid)ThedullingModFluids.FLOWING_DULLGEL.get(), RenderType.translucent());
      }
   }
}
