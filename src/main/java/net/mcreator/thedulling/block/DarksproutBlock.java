package net.mcreator.thedulling.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.PlantType;

public class DarksproutBlock extends FlowerBlock {
   public DarksproutBlock() {
      super(
         () -> MobEffects.MOVEMENT_SPEED,
         100,
         Properties.of()
            .mapColor(MapColor.PLANT)
            .sound(SoundType.POLISHED_DEEPSLATE)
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
}
