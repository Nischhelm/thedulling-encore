package net.mcreator.thedulling.block;

import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.PlantType;

public class VeilmawBlock extends FlowerBlock {
   public VeilmawBlock() {
      super(
         () -> MobEffects.MOVEMENT_SPEED,
         100,
         Properties.of()
            .mapColor(MapColor.DIRT)
            .sound(SoundType.SHROOMLIGHT)
            .strength(1.0F, 1.0F)
            .noOcclusion()
            .dynamicShape()
            .offsetType(OffsetType.XZ)
            .pushReaction(PushReaction.DESTROY)
      );
   }

   public int getEffectDuration() {
      return 100;
   }

   public boolean mayPlaceOn(BlockState groundState, BlockGetter worldIn, BlockPos pos) {
      return groundState.is((Block)ThedullingModBlocks.DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.DULLROCK.get())
         || groundState.is((Block)ThedullingModBlocks.PACKED_DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.WEATHERED_DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.MARKED_DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.DULLNODE.get())
         || groundState.is((Block)ThedullingModBlocks.PORESTONE.get())
         || groundState.is((Block)ThedullingModBlocks.DULLSTONE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.DULLSTONE_BRICK_STAIRS.get())
         || groundState.is((Block)ThedullingModBlocks.DULLSTONE_BRICK_SLAB.get())
         || groundState.is((Block)ThedullingModBlocks.DULLSTONE_BRICK_WALL.get())
         || groundState.is((Block)ThedullingModBlocks.CRACKED_DULLSTONE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.CHISELED_DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.DULLSTONE_PILLAR.get())
         || groundState.is((Block)ThedullingModBlocks.WATCHFUL_DULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.WATCHFUL_DULLSTONE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.BLOOMSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.SWARDSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.POLISHED_DARKSLATE.get())
         || groundState.is((Block)ThedullingModBlocks.CHISELED_DARKSLATE.get())
         || groundState.is((Block)ThedullingModBlocks.WATCHFUL_DARKSLATE.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE_BRICK_SLAB.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE_BRICK_STAIRS.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE_BRICK_WALL.get())
         || groundState.is((Block)ThedullingModBlocks.WEEPERS_LANTERN.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE_PILLAR.get())
         || groundState.is((Block)ThedullingModBlocks.POLISHED_BLOOMSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.BLOOMSTONE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.BLOOMSTONE_PILLAR.get())
         || groundState.is((Block)ThedullingModBlocks.CHISELED_BLOOMSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.BLOOMSTONE_BRICK_STAIRS.get())
         || groundState.is((Block)ThedullingModBlocks.BLOOMSTONE_BRICK_SLAB.get())
         || groundState.is((Block)ThedullingModBlocks.BLOOMSTONE_BRICK_WALL.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE_TILES.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE_TILE_STAIRS.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE_TILE_SLAB.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE_TILE_FENCE.get())
         || groundState.is((Block)ThedullingModBlocks.DARKSLATE_TILE_FENCE_GATE.get())
         || groundState.is((Block)ThedullingModBlocks.EMBERSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.CARMINE_ORE.get())
         || groundState.is((Block)ThedullingModBlocks.ENDULLSTONE.get())
         || groundState.is((Block)ThedullingModBlocks.ENDULLSTONE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.WATCHFUL_ENDULLSTONE_BRICKS.get())
         || groundState.is((Block)ThedullingModBlocks.DULLSLAG.get())
         || groundState.is((Block)ThedullingModBlocks.DULLSOIL.get())
         || groundState.is((Block)ThedullingModBlocks.THEOLITH.get())
         || groundState.is((Block)ThedullingModBlocks.SMOOTH_THEOLITH.get())
         || groundState.is((Block)ThedullingModBlocks.RITUAL_CORE.get())
         || groundState.is((Block)ThedullingModBlocks.RESTORING_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.REPAIRING_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.REVEALING_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.CONFORMING_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.MARINE_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.FREEZING_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.EXPERIENCE_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.WARP_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.WARRIOR_SACRIFICE.get())
         || groundState.is((Block)ThedullingModBlocks.LUST_SACRIFICE.get());
   }

   public boolean canSurvive(BlockState blockstate, LevelReader worldIn, BlockPos pos) {
      BlockPos blockpos = pos.below();
      BlockState groundState = worldIn.getBlockState(blockpos);
      return this.mayPlaceOn(groundState, worldIn, blockpos);
   }

   public PlantType getPlantType(BlockGetter world, BlockPos pos) {
      return PlantType.CAVE;
   }

   public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
      super.stepOn(level, pos, state, entity);
      this.tryTriggerTrap(level, pos, state, entity);
   }

   public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
      super.entityInside(state, level, pos, entity);
      this.tryTriggerTrap(level, pos, state, entity);
   }

   private void tryTriggerTrap(Level level, BlockPos pos, BlockState state, Entity entity) {
      if (!level.isClientSide) {
         if (level instanceof ServerLevel sl) {
            if (entity instanceof LivingEntity le) {
               if (!this.isDullAlly(le)) {
                  level.destroyBlock(pos, false);
                  Entity spawn = entity instanceof Player
                     ? ((EntityType)ThedullingModEntities.SHAMBLING.get()).create(sl)
                     : ((EntityType)ThedullingModEntities.VEIL.get()).create(sl);
                  if (spawn != null) {
                     spawn.moveTo((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
                     sl.addFreshEntity(spawn);
                  }
               }
            }
         }
      }
   }

   private boolean isDullAlly(LivingEntity e) {
      if (e == null) {
         return false;
      } else {
         if (e instanceof Mob m && VeilMindControl.isVeiled(m)) {
            return true;
         }

         return e.getAttributes() != null
               && ThedullingModAttributes.DULL != null
               && ThedullingModAttributes.DULL.get() != null
               && e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
            : false;
      }
   }
}
