package net.mcreator.thedulling.fluid;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModFluidTypes;
import net.mcreator.thedulling.init.ThedullingModFluids;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.fluids.ForgeFlowingFluid.Properties;

public abstract class DullgelFluid extends ForgeFlowingFluid {
   public static final Properties PROPERTIES = new Properties(
         () -> (FluidType)ThedullingModFluidTypes.DULLGEL_TYPE.get(),
         () -> (Fluid)ThedullingModFluids.DULLGEL.get(),
         () -> (Fluid)ThedullingModFluids.FLOWING_DULLGEL.get()
      )
      .explosionResistance(100.0F)
      .tickRate(100)
      .slopeFindDistance(2)
      .block(() -> (LiquidBlock)ThedullingModBlocks.DULLGEL.get());

   private DullgelFluid() {
      super(PROPERTIES);
   }

   public ParticleOptions getDripParticle() {
      return ParticleTypes.ITEM_SLIME;
   }

   public static class Flowing extends DullgelFluid {
      protected void createFluidStateDefinition(Builder<Fluid, FluidState> builder) {
         super.createFluidStateDefinition(builder);
         builder.add(new Property[]{LEVEL});
      }

      public int getAmount(FluidState state) {
         return (Integer)state.getValue(LEVEL);
      }

      public boolean isSource(FluidState state) {
         return false;
      }
   }

   public static class Source extends DullgelFluid {
      public int getAmount(FluidState state) {
         return 8;
      }

      public boolean isSource(FluidState state) {
         return true;
      }
   }
}
