package net.mcreator.thedulling.block;

import java.util.List;
import javax.annotation.Nullable;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class RadiantWardBlock extends Block {
   private static final ResourceLocation HEART_DIM = ResourceLocation.fromNamespaceAndPath("thedulling", "heart_of_the_dulling");

   public RadiantWardBlock() {
      super(
         Properties.of()
            .sound(SoundType.NETHERITE_BLOCK)
            .strength(1.0F, 10.0F)
            .lightLevel(s -> 15)
            .hasPostProcess((bs, br, bp) -> true)
            .emissiveRendering((bs, br, bp) -> true)
      );
   }

   public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(stack, level, list, flag);
      list.add(Component.translatable("block.thedulling.radiant_ward.description_0"));
   }

   public int getLightBlock(BlockState state, BlockGetter world, BlockPos pos) {
      return 15;
   }

   public boolean canConnectRedstone(BlockState state, BlockGetter world, BlockPos pos, @Nullable Direction side) {
      return true;
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
      super.onPlace(state, level, pos, oldState, moving);
      if (!level.isClientSide && level.hasNeighborSignal(pos)) {
         this.trigger(level, pos);
      }
   }

   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block blockFrom, BlockPos fromPos, boolean isMoving) {
      super.neighborChanged(state, level, pos, blockFrom, fromPos, isMoving);
      if (!level.isClientSide && level.hasNeighborSignal(pos)) {
         this.trigger(level, pos);
      }
   }

   private void trigger(Level level, BlockPos pos) {
      level.removeBlock(pos, false);
      if (level.dimension().location().equals(HEART_DIM)) {
         level.explode((Entity)null, (double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 10.0F, ExplosionInteraction.BLOCK);
      } else {
         EntityType<?> type = (EntityType<?>)ThedullingModEntities.RADIANT_GOLEM.get();
         Entity golem = type.create(level);
         if (golem != null) {
            golem.moveTo((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(golem);
         }
      }
   }
}
