package net.mcreator.thedulling.event;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ManaSpringsWaterPlacementEvent {
   private static final TagKey<Biome> COOL_OFF = TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("thedulling", "cool_off"));

   @SubscribeEvent
   public static void onRightClickBlock(RightClickBlock event) {
      Level level = event.getLevel();
      Player player = event.getEntity();
      InteractionHand hand = event.getHand();
      ItemStack stack = player.getItemInHand(hand);
      if (stack.getItem() == Items.WATER_BUCKET) {
         BlockPos clickedPos = event.getPos();
         Direction face = event.getFace();
         if (face != null) {
            BlockPos placePos;
            BlockState state;
            Block block;
            boolean var10000;
            label105: {
               placePos = clickedPos;
               state = level.getBlockState(clickedPos);
               block = state.getBlock();
               label86:
               if (!state.isAir() && !state.canBeReplaced(Fluids.WATER)) {
                  if (block instanceof LiquidBlockContainer container && container.canPlaceLiquid(level, clickedPos, state, Fluids.WATER)) {
                     break label86;
                  }

                  var10000 = false;
                  break label105;
               }

               var10000 = true;
            }

            boolean canPlaceHere = var10000;
            if (!canPlaceHere) {
               label106: {
                  placePos = clickedPos.relative(face);
                  state = level.getBlockState(placePos);
                  block = state.getBlock();
                  label73:
                  if (!state.isAir() && !state.canBeReplaced(Fluids.WATER)) {
                     if (block instanceof LiquidBlockContainer container && container.canPlaceLiquid(level, placePos, state, Fluids.WATER)) {
                        break label73;
                     }

                     var10000 = false;
                     break label106;
                  }

                  var10000 = true;
               }

               canPlaceHere = var10000;
               if (!canPlaceHere) {
                  return;
               }
            }

            if (level.getBiome(placePos).is(COOL_OFF)) {
               event.setCanceled(true);
               event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
               if (!level.isClientSide) {
                  boolean placed = false;
                  if (block instanceof LiquidBlockContainer container) {
                     if (!container.canPlaceLiquid(level, placePos, state, Fluids.WATER)) {
                        return;
                     }

                     container.placeLiquid(level, placePos, state, Fluids.WATER.defaultFluidState());
                     placed = true;
                  } else {
                     if (!state.isAir() && state.canBeReplaced(Fluids.WATER) && !state.liquid()) {
                        level.destroyBlock(placePos, true);
                     }

                     placed = level.setBlock(placePos, Fluids.WATER.defaultFluidState().createLegacyBlock(), 11) || state.getFluidState().isSource();
                     if (!placed) {
                        return;
                     }
                  }

                  level.scheduleTick(placePos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
                  level.playSound(null, placePos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                  if (!player.getAbilities().instabuild) {
                     player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                  }

                  player.awardStat(Stats.ITEM_USED.get(Items.WATER_BUCKET));
               }
            }
         }
      }
   }
}
