package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.procedures.DullsproutMobplayerCollidesWithPlantProcedure;
import net.mcreator.thedulling.procedures.DullsproutPlantAddedProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.PlantType;

public class DullsprigBlock extends FlowerBlock {
   public DullsprigBlock() {
      super(
         () -> (MobEffect)ThedullingModMobEffects.HERETIC.get(),
         100,
         Properties.of()
            .mapColor(MapColor.PLANT)
            .sound(SoundType.SHROOMLIGHT)
            .strength(1.0F, 5.0F)
            .noOcclusion()
            .dynamicShape()
            .offsetType(OffsetType.XZ)
            .pushReaction(PushReaction.DESTROY)
      );
   }

   public int getEffectDuration() {
      return 100;
   }

   public PlantType getPlantType(BlockGetter world, BlockPos pos) {
      return PlantType.CAVE;
   }

   public void onPlace(BlockState blockstate, Level world, BlockPos pos, BlockState oldState, boolean moving) {
      super.onPlace(blockstate, world, pos, oldState, moving);
      DullsproutPlantAddedProcedure.execute();
   }

   public void entityInside(BlockState blockstate, Level world, BlockPos pos, Entity entity) {
      super.entityInside(blockstate, world, pos, entity);
      DullsproutMobplayerCollidesWithPlantProcedure.execute(entity);
   }
}
