package net.mcreator.thedulling.item;

import java.util.List;
import java.util.Objects;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.world.DullingPointsData;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling"
)
public class ApostasyItem extends Item {
   private static final int USE_TICKS = 40;
   private static final int COOLDOWN_TICKS = 20;
   private static final int RADIUS = 128;
   private static final int BLOCKS_PER_TICK = 1200;
   private static final String K_ACTIVE = "apostasy_active";
   private static final String K_SHELL = "apostasy_shell";
   private static final String K_SHELL_IDX = "apostasy_shell_idx";
   private static final String K_CX = "apostasy_cx";
   private static final String K_CY = "apostasy_cy";
   private static final String K_CZ = "apostasy_cz";
   private static final String K_DIM = "apostasy_dim";

   public ApostasyItem() {
      super(new Properties().durability(5).fireResistant().rarity(Rarity.EPIC));
   }

   public UseAnim getUseAnimation(ItemStack itemstack) {
      return UseAnim.BOW;
   }

   public int getUseDuration(ItemStack stack) {
      return 40;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!isAllowedDimension(level)) {
         if (!level.isClientSide) {
            player.displayClientMessage(Component.literal("This dimension is too far gone...").withStyle(ChatFormatting.RED), false);
         }

         return InteractionResultHolder.pass(stack);
      } else if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.pass(stack);
      } else {
         player.startUsingItem(hand);
         return InteractionResultHolder.consume(stack);
      }
   }

   public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
      if (level.isClientSide) {
         return stack;
      } else if (user instanceof Player player) {
         if (!isAllowedDimension(level)) {
            player.displayClientMessage(Component.literal("This dimension is too far gone...").withStyle(ChatFormatting.RED), false);
            return stack;
         } else {
            player.getCooldowns().addCooldown(this, 20);
            level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.5F);
            stack.hurtAndBreak(1, player, p -> {
               InteractionHand used = p.getUsedItemHand();
               p.broadcastBreakEvent(used);
               p.setItemInHand(used, new ItemStack((ItemLike)ThedullingModItems.HERESY.get()));
            });
            if (stack.isEmpty()) {
               return new ItemStack((ItemLike)ThedullingModItems.HERESY.get());
            } else {
               startJob(player, (ServerLevel)level);
               ServerLevel serverLevel = (ServerLevel)level;
               DullingPointsData.get(serverLevel).removePoints(serverLevel, 1000);
               DullingWorldData.get(serverLevel).getInfectionTier(serverLevel);
               return stack;
            }
         }
      } else {
         return stack;
      }
   }

   private static boolean isAllowedDimension(Level level) {
      ResourceLocation dimId = level.dimension().location();
      return "thedulling".equals(dimId.getNamespace()) ? false : !Level.END.location().equals(dimId);
   }

   private static void startJob(Player player, ServerLevel level) {
      CompoundTag tag = player.getPersistentData();
      tag.putBoolean("apostasy_active", true);
      tag.putInt("apostasy_shell", 0);
      tag.putInt("apostasy_shell_idx", 0);
      tag.putInt("apostasy_cx", player.blockPosition().getX());
      tag.putInt("apostasy_cy", player.blockPosition().getY());
      tag.putInt("apostasy_cz", player.blockPosition().getZ());
      tag.putString("apostasy_dim", level.dimension().location().toString());
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent e) {
      if (e.phase == Phase.END) {
         if (e.player.level() instanceof ServerLevel level) {
            Player player = e.player;
            CompoundTag tag = player.getPersistentData();
            if (tag.getBoolean("apostasy_active")) {
               String dim = tag.getString("apostasy_dim");
               if (!Objects.equals(dim, level.dimension().location().toString())) {
                  tag.putBoolean("apostasy_active", false);
               } else {
                  int cx = tag.getInt("apostasy_cx");
                  int cy = tag.getInt("apostasy_cy");
                  int cz = tag.getInt("apostasy_cz");
                  int shell = tag.getInt("apostasy_shell");
                  int shellIdx = tag.getInt("apostasy_shell_idx");
                  int processedInSphere = 0;
                  int[] off = new int[3];
                  Fluid dullgelFluid = (Fluid)ForgeRegistries.FLUIDS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullgel"));

                  while (shell <= 128 && processedInSphere < 1200) {
                     int shellCount = shellPointCount(shell);

                     while (shellIdx < shellCount && processedInSphere < 1200) {
                        fillShellOffset(shell, shellIdx, off);
                        shellIdx++;
                        int dx = off[0];
                        int dy = off[1];
                        int dz = off[2];
                        int dist2 = dx * dx + dy * dy + dz * dz;
                        if (dist2 <= 16384) {
                           processedInSphere++;
                           BlockPos pos = new BlockPos(cx + dx, cy + dy, cz + dz);
                           if (level.isLoaded(pos)) {
                              BlockState oldState = level.getBlockState(pos);
                              BlockState newState = purifiedState(oldState, dullgelFluid);
                              if (newState != null && !oldState.equals(newState)) {
                                 level.setBlock(pos, newState, 3);
                                 if (level.dimension().equals(Level.OVERWORLD)) {
                                    DullingWorldData.get(level).onBlockChanged(level, pos, oldState, newState);
                                 }
                              }
                           }
                        }
                     }

                     if (shellIdx >= shellCount) {
                        shell++;
                        shellIdx = 0;
                     }
                  }

                  tag.putInt("apostasy_shell", shell);
                  tag.putInt("apostasy_shell_idx", shellIdx);
                  if (shell > 128) {
                     tag.putBoolean("apostasy_active", false);
                  }
               }
            }
         }
      }
   }

   private static int shellPointCount(int shell) {
      if (shell <= 0) {
         return 1;
      } else {
         int side = shell * 2 + 1;
         int inner = side - 2;
         return 2 * side * side + 2 * inner * side + 2 * inner * inner;
      }
   }

   private static void fillShellOffset(int shell, int idx, int[] out) {
      if (shell <= 0) {
         out[0] = 0;
         out[1] = 0;
         out[2] = 0;
      } else {
         int side = shell * 2 + 1;
         int inner = side - 2;
         int faceSizeX = side * side;
         if (idx < faceSizeX) {
            out[0] = -shell;
            out[1] = idx / side - shell;
            out[2] = idx % side - shell;
         } else {
            idx -= faceSizeX;
            if (idx < faceSizeX) {
               out[0] = shell;
               out[1] = idx / side - shell;
               out[2] = idx % side - shell;
            } else {
               idx -= faceSizeX;
               int faceSizeY = inner * side;
               if (idx < faceSizeY) {
                  out[1] = -shell;
                  out[0] = idx / side - (shell - 1);
                  out[2] = idx % side - shell;
               } else {
                  idx -= faceSizeY;
                  if (idx < faceSizeY) {
                     out[1] = shell;
                     out[0] = idx / side - (shell - 1);
                     out[2] = idx % side - shell;
                  } else {
                     idx -= faceSizeY;
                     int faceSizeZ = inner * inner;
                     if (idx < faceSizeZ) {
                        out[2] = -shell;
                        out[0] = idx / inner - (shell - 1);
                        out[1] = idx % inner - (shell - 1);
                     } else {
                        idx -= faceSizeZ;
                        out[2] = shell;
                        out[0] = idx / inner - (shell - 1);
                        out[1] = idx % inner - (shell - 1);
                     }
                  }
               }
            }
         }
      }
   }

   private static BlockState purifiedState(BlockState oldState, Fluid dullgelFluid) {
      if (dullgelFluid != null && oldState.getFluidState().getType() == dullgelFluid) {
         return oldState.getFluidState().isSource() ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
      } else {
         Block oldBlock = oldState.getBlock();
         ResourceLocation id = ForgeRegistries.BLOCKS.getKey(oldBlock);
         if (id != null && "thedulling".equals(id.getNamespace())) {
            String var4 = id.getPath();
            switch (var4) {
               case "dullstone":
                  return as(oldState, Blocks.STONE);
               case "dullrock":
                  return as(oldState, Blocks.COBBLESTONE);
               case "dullsoil":
                  return as(oldState, Blocks.DIRT);
               case "dullstone_bricks":
                  return as(oldState, Blocks.STONE_BRICKS);
               case "dullstone_brick_stairs":
                  return as(oldState, Blocks.STONE_BRICK_STAIRS);
               case "dullstone_brick_slab":
                  return as(oldState, Blocks.STONE_BRICK_SLAB);
               case "dullstone_brick_wall":
                  return as(oldState, Blocks.STONE_BRICK_WALL);
               case "watchful_dullstone_bricks":
                  return as(oldState, Blocks.MOSSY_STONE_BRICKS);
               case "watchful_dullstone_brick_stairs":
                  return as(oldState, Blocks.MOSSY_STONE_BRICK_STAIRS);
               case "watchful_dullstone_brick_slab":
                  return as(oldState, Blocks.MOSSY_STONE_BRICK_SLAB);
               case "watchful_dullstone_brick_wall":
                  return as(oldState, Blocks.MOSSY_STONE_BRICK_WALL);
               case "cracked_dullstone_bricks":
                  return as(oldState, Blocks.CRACKED_STONE_BRICKS);
               case "chiseled_dullstone":
                  return as(oldState, Blocks.CHISELED_STONE_BRICKS);
               case "polished_dullstone":
                  return as(oldState, Blocks.SMOOTH_STONE);
               case "corner_dullstone":
                  return as(oldState, Blocks.STONE);
               case "watchful_corner_dullstone":
                  return as(oldState, Blocks.MOSSY_STONE_BRICKS);
               case "dullstone_pillar":
                  return as(oldState, Blocks.STONE);
               case "watchful_dullstone_pillar":
                  return as(oldState, Blocks.MOSSY_STONE_BRICKS);
               case "watchful_dullstone":
                  return as(oldState, Blocks.MOSSY_STONE_BRICKS);
               case "darkslate":
                  return as(oldState, Blocks.DEEPSLATE);
               case "darkslate_bricks":
                  return as(oldState, Blocks.DEEPSLATE_BRICKS);
               case "darkslate_brick_stairs":
                  return as(oldState, Blocks.DEEPSLATE_BRICK_STAIRS);
               case "darkslate_brick_slab":
                  return as(oldState, Blocks.DEEPSLATE_BRICK_SLAB);
               case "darkslate_brick_wall":
                  return as(oldState, Blocks.DEEPSLATE_BRICK_WALL);
               case "darkslate_tiles":
                  return as(oldState, Blocks.DEEPSLATE_TILES);
               case "darkslate_tile_stairs":
                  return as(oldState, Blocks.DEEPSLATE_TILE_STAIRS);
               case "darkslate_tile_slab":
                  return as(oldState, Blocks.DEEPSLATE_TILE_SLAB);
               case "darkslate_tile_wall":
                  return as(oldState, Blocks.DEEPSLATE_TILE_WALL);
               case "darkslate_tile_fence":
               case "darkslate_tile_fence_gate":
                  return Blocks.AIR.defaultBlockState();
               case "polished_darkslate":
                  return as(oldState, Blocks.POLISHED_DEEPSLATE);
               case "darkslate_pillar":
                  return as(oldState, Blocks.DEEPSLATE);
               case "watchful_darkslate":
                  return as(oldState, Blocks.DEEPSLATE_BRICKS);
               case "chiseled_darkslate":
                  return as(oldState, Blocks.CHISELED_DEEPSLATE);
               case "marinestone":
                  return as(oldState, Blocks.PRISMARINE);
               case "marine_lantern":
                  return as(oldState, Blocks.SEA_LANTERN);
               case "marinestone_bricks":
                  return as(oldState, Blocks.PRISMARINE_BRICKS);
               case "oozing_marinestone":
                  return as(oldState, Blocks.DARK_PRISMARINE);
               case "weepers_lantern":
                  return as(oldState, Blocks.REDSTONE_LAMP);
               case "dullslag":
                  return as(oldState, Blocks.MAGMA_BLOCK);
               case "theolith":
               case "smooth_theolith":
                  return as(oldState, Blocks.DRIPSTONE_BLOCK);
               case "foraminite":
                  return as(oldState, Blocks.TUFF);
               case "dullsprout":
               case "dullsprig":
               case "dullzome":
               case "dullgrowth":
               case "dullfire":
                  return Blocks.AIR.defaultBlockState();
               default:
                  return null;
            }
         } else {
            return null;
         }
      }
   }

   private static BlockState as(BlockState oldState, Block target) {
      return copySharedProperties(oldState, target.defaultBlockState());
   }

   private static BlockState copySharedProperties(BlockState from, BlockState to) {
      for (Property<?> prop : to.getProperties()) {
         if (from.hasProperty(prop)) {
            to = copyProperty(from, to, prop);
         }
      }

      return to;
   }

   private static <T extends Comparable<T>> BlockState copyProperty(BlockState from, BlockState to, Property<T> prop) {
      return to.setValue(prop, from.getValue(prop));
   }

   @OnlyIn(Dist.CLIENT)
   public boolean isFoil(ItemStack itemstack) {
      return true;
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(stack, level, list, flag);
      list.add(
         Component.literal(
               "Hold RMB to purify Dulling blocks within 128 blocks. If enough are purified within a Dulling Chunk, it will be freed from the Dulling. Also subtracts 1000 points from the Dulling."
            )
            .withStyle(ChatFormatting.GRAY)
      );
      list.add(Component.literal("Will not purify Dull Nodes.").withStyle(ChatFormatting.DARK_GRAY));
   }
}
