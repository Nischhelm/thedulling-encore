package net.mcreator.thedulling.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.common.IPlantable;

public class SwardstoneBlock extends Block {
   public static final BooleanProperty GLOWING = BooleanProperty.create("glowing");
   private static final ResourceLocation DULL_ATTR_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "dull");

   public SwardstoneBlock() {
      super(Properties.of().sound(SoundType.NYLIUM).strength(2.5F, 9.0F).requiresCorrectToolForDrops().speedFactor(1.0F));
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(GLOWING, Boolean.FALSE));
   }

   public int getLightEmission(BlockState state, BlockGetter world, BlockPos pos) {
      return state.getValue(GLOWING) ? 5 : 0;
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public boolean canSustainPlant(BlockState state, BlockGetter world, BlockPos pos, Direction direction, IPlantable plantable) {
      return true;
   }

   public void attack(BlockState state, Level level, BlockPos pos, Player player) {
      if (!level.isClientSide) {
         this.triggerGlow(level, pos, state);
      }

      super.attack(state, level, pos, player);
   }

   public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
      if (!level.isClientSide) {
         boolean shouldGlow = true;
         if (entity instanceof LivingEntity living) {
            Attribute dull = (Attribute)BuiltInRegistries.ATTRIBUTE.get(DULL_ATTR_ID);
            if (dull != null && living.getAttribute(dull) != null) {
               shouldGlow = false;
            }
         }

         if (shouldGlow) {
            this.triggerGlow(level, pos, state);
         }
      }

      super.stepOn(level, pos, state, entity);
   }

   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos fromPos, boolean isMoving) {
      if (!level.isClientSide) {
         this.triggerGlow(level, pos, state);
      }

      super.neighborChanged(state, level, pos, neighborBlock, fromPos, isMoving);
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{GLOWING});
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if ((Boolean)state.getValue(GLOWING)) {
         level.setBlock(pos, (BlockState)state.setValue(GLOWING, Boolean.FALSE), 2);
      }
   }

   private void triggerGlow(Level level, BlockPos pos, BlockState state) {
      if (!(Boolean)state.getValue(GLOWING)) {
         level.setBlock(pos, (BlockState)state.setValue(GLOWING, Boolean.TRUE), 2);
      }

      int delay = 60 + level.getRandom().nextInt(21);
      level.scheduleTick(pos, this, delay);
   }
}
