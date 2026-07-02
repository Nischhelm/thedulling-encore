package net.mcreator.thedulling.item;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.mcreator.thedulling.SeamlessPortalData;
import net.mcreator.thedulling.SeamlessPortalManager;
import net.mcreator.thedulling.SeamlessPortalNetwork;
import net.mcreator.thedulling.block.SeamlessPortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

public abstract class AbstractPortalStaffItem extends Item {
   private static final ResourceLocation PORTAL_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "seamless_portal");
   private static final String TAG_OWNED_PORTALS = "PortalStaffOwnedPortals";
   private static final String TAG_PENDING_DIM = "PortalStaffPendingDimension";
   private static final String TAG_PENDING_X = "PortalStaffPendingX";
   private static final String TAG_PENDING_Y = "PortalStaffPendingY";
   private static final String TAG_PENDING_Z = "PortalStaffPendingZ";
   private final boolean unlimitedPortals;

   protected AbstractPortalStaffItem(Properties properties, boolean unlimitedPortals) {
      super(properties);
      this.unlimitedPortals = unlimitedPortals;
   }

   public InteractionResult useOn(UseOnContext context) {
      Level level = context.getLevel();
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      } else if (level instanceof ServerLevel serverLevel) {
         if (context.getPlayer() instanceof ServerPlayer player) {
            ItemStack var15 = context.getItemInHand();
            pruneInvalidOwnedPortals(serverLevel.getServer(), var15);
            repairPendingFromSingleUnlinkedPortal(serverLevel, var15);
            if (player.isShiftKeyDown()) {
               int destroyed = this.destroyAllOwnedPortals(serverLevel.getServer(), var15);
               player.displayClientMessage(Component.literal("Destroyed " + destroyed + " staff portal(s)."), true);
               return InteractionResult.CONSUME;
            } else {
               BlockPos clickedPos = context.getClickedPos();
               BlockState clickedState = serverLevel.getBlockState(clickedPos);
               if (clickedState.getBlock() instanceof SeamlessPortalBlock) {
                  if (this.destroyOwnedPortalAt(serverLevel, var15, clickedPos)) {
                     player.displayClientMessage(Component.literal("Destroyed staff portal."), true);
                     return InteractionResult.CONSUME;
                  } else {
                     player.displayClientMessage(Component.literal("That portal was not made by this staff."), true);
                     return InteractionResult.CONSUME;
                  }
               } else {
                  List<AbstractPortalStaffItem.StaffPortalRef> owned = readOwnedPortals(var15);
                  if (!this.unlimitedPortals && owned.size() >= 2 && !hasPendingPortal(var15)) {
                     player.displayClientMessage(Component.literal("This staff already has two linked portals."), true);
                     return InteractionResult.CONSUME;
                  } else {
                     Direction facing = context.getClickedFace();
                     Direction rotation = player.getDirection();
                     if (!rotation.getAxis().isHorizontal()) {
                        rotation = Direction.NORTH;
                     }

                     BlockPos placePos = clickedPos.relative(facing);
                     if (!this.canPlacePortalAt(serverLevel, placePos)) {
                        player.displayClientMessage(Component.literal("Cannot place portal there."), true);
                        return InteractionResult.CONSUME;
                     } else {
                        AbstractPortalStaffItem.StaffPortalRef pending = getPendingPortal(var15);
                        if (pending != null) {
                           ServerLevel pendingLevel = getLevel(serverLevel.getServer(), pending.dimension());
                           if (pendingLevel != null && isPortalBlock(pendingLevel, pending.pos())) {
                              if (!this.unlimitedPortals && owned.size() >= 2) {
                                 player.displayClientMessage(Component.literal("This staff already has two linked portals."), true);
                                 return InteractionResult.CONSUME;
                              } else if (!pending.dimension().equals(serverLevel.dimension().location())) {
                                 player.displayClientMessage(Component.literal("Both portals must be in the same dimension."), true);
                                 return InteractionResult.CONSUME;
                              } else if (!this.placePortal(serverLevel, placePos, facing, rotation)) {
                                 player.displayClientMessage(Component.literal("Could not create portal."), true);
                                 return InteractionResult.CONSUME;
                              } else {
                                 addOwnedPortal(var15, new AbstractPortalStaffItem.StaffPortalRef(serverLevel.dimension().location(), placePos));
                                 clearPendingPortal(var15);
                                 SeamlessPortalData data = SeamlessPortalData.get(serverLevel.getServer());
                                 data.link(serverLevel, pending.pos(), placePos);
                                 SeamlessPortalNetwork.syncToAllInLevel(serverLevel);
                                 playPortalSound(serverLevel, placePos);
                                 player.displayClientMessage(Component.literal("Portals linked."), true);
                                 return InteractionResult.CONSUME;
                              }
                           } else {
                              clearPendingPortal(var15);
                              player.displayClientMessage(Component.literal("First portal no longer exists."), true);
                              return InteractionResult.CONSUME;
                           }
                        } else if (!this.placePortal(serverLevel, placePos, facing, rotation)) {
                           player.displayClientMessage(Component.literal("Could not create portal."), true);
                           return InteractionResult.CONSUME;
                        } else {
                           AbstractPortalStaffItem.StaffPortalRef newRef = new AbstractPortalStaffItem.StaffPortalRef(
                              serverLevel.dimension().location(), placePos
                           );
                           addOwnedPortal(var15, newRef);
                           setPendingPortal(var15, newRef);
                           playPortalSound(serverLevel, placePos);
                           player.displayClientMessage(Component.literal("First portal created."), true);
                           return InteractionResult.CONSUME;
                        }
                     }
                  }
               }
            }
         } else {
            return InteractionResult.PASS;
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResultHolder.success(stack);
      } else if (level instanceof ServerLevel serverLevel) {
         if (player instanceof ServerPlayer serverPlayer) {
            if (serverPlayer.isShiftKeyDown()) {
               int destroyed = this.destroyAllOwnedPortals(serverLevel.getServer(), stack);
               serverPlayer.displayClientMessage(Component.literal("Destroyed " + destroyed + " staff portal(s)."), true);
               return InteractionResultHolder.consume(stack);
            } else {
               return InteractionResultHolder.pass(stack);
            }
         } else {
            return InteractionResultHolder.pass(stack);
         }
      } else {
         return InteractionResultHolder.pass(stack);
      }
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean selected) {
      super.inventoryTick(stack, level, entity, slotId, selected);
      if (!level.isClientSide()) {
         if (entity instanceof ServerPlayer player) {
            if (!selected) {
               AbstractPortalStaffItem.StaffPortalRef pending = getPendingPortal(stack);
               if (pending != null) {
                  ServerLevel pendingLevel = getLevel(player.server, pending.dimension());
                  if (pendingLevel != null) {
                     this.destroyOwnedPortalAt(pendingLevel, stack, pending.pos());
                  }

                  clearPendingPortal(stack);
               }
            }
         }
      }
   }

   private boolean placePortal(ServerLevel level, BlockPos pos, Direction facing, Direction rotation) {
      Block block = (Block)BuiltInRegistries.BLOCK.get(PORTAL_ID);
      if (!(block instanceof SeamlessPortalBlock)) {
         return false;
      } else if (!this.canPlacePortalAt(level, pos)) {
         return false;
      } else {
         BlockState state = (BlockState)((BlockState)block.defaultBlockState().setValue(SeamlessPortalBlock.FACING, facing))
            .setValue(SeamlessPortalBlock.ROTATION, rotation);
         level.setBlock(pos, state, 3);
         SeamlessPortalNetwork.syncToAllInLevel(level);
         return true;
      }
   }

   private boolean canPlacePortalAt(ServerLevel level, BlockPos pos) {
      return !level.isLoaded(pos) ? false : level.getBlockState(pos).isAir();
   }

   private boolean destroyOwnedPortalAt(ServerLevel level, ItemStack stack, BlockPos pos) {
      AbstractPortalStaffItem.StaffPortalRef ref = new AbstractPortalStaffItem.StaffPortalRef(level.dimension().location(), pos);
      if (!isOwnedPortal(stack, ref)) {
         return false;
      } else {
         SeamlessPortalData data = SeamlessPortalData.get(level.getServer());
         SeamlessPortalData.PortalRef linked = data.getLinked(level, pos);
         SeamlessPortalManager.destroyPortal(level, pos, true);
         removeOwnedPortal(stack, ref);
         AbstractPortalStaffItem.StaffPortalRef pending = getPendingPortal(stack);
         if (pending != null && sameRef(pending, ref)) {
            clearPendingPortal(stack);
         }

         if (linked != null) {
            AbstractPortalStaffItem.StaffPortalRef linkedRef = new AbstractPortalStaffItem.StaffPortalRef(linked.dimension(), linked.pos());
            if (isOwnedPortal(stack, linkedRef)) {
               ServerLevel linkedLevel = getLevel(level.getServer(), linkedRef.dimension());
               if (linkedLevel != null && isPortalBlock(linkedLevel, linkedRef.pos())) {
                  setPendingPortal(stack, linkedRef);
               }
            }
         }

         return true;
      }
   }

   private int destroyAllOwnedPortals(MinecraftServer server, ItemStack stack) {
      List<AbstractPortalStaffItem.StaffPortalRef> owned = new ArrayList<>(readOwnedPortals(stack));
      int destroyed = 0;

      for (AbstractPortalStaffItem.StaffPortalRef ref : owned) {
         ServerLevel level = getLevel(server, ref.dimension());
         if (level != null && isPortalBlock(level, ref.pos()) && SeamlessPortalManager.destroyPortal(level, ref.pos(), true)) {
            destroyed++;
         }
      }

      clearOwnedPortals(stack);
      clearPendingPortal(stack);
      return destroyed;
   }

   private static void playPortalSound(ServerLevel level, BlockPos pos) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "portal"));
      if (sound != null) {
         float pitch = 0.9F + level.random.nextFloat() * 0.2F;
         level.playSound(null, pos, sound, SoundSource.PLAYERS, 1.0F, pitch);
      }
   }

   private static ServerLevel getLevel(MinecraftServer server, ResourceLocation dimension) {
      if (server != null && dimension != null) {
         ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, dimension);
         return server.getLevel(key);
      } else {
         return null;
      }
   }

   private static boolean isPortalBlock(ServerLevel level, BlockPos pos) {
      return level != null && pos != null && level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof SeamlessPortalBlock;
   }

   private static void pruneInvalidOwnedPortals(MinecraftServer server, ItemStack stack) {
      List<AbstractPortalStaffItem.StaffPortalRef> owned = readOwnedPortals(stack);
      List<AbstractPortalStaffItem.StaffPortalRef> kept = new ArrayList<>();

      for (AbstractPortalStaffItem.StaffPortalRef ref : owned) {
         ServerLevel level = getLevel(server, ref.dimension());
         if (level != null && isPortalBlock(level, ref.pos())) {
            kept.add(ref);
         }
      }

      writeOwnedPortals(stack, kept);
      AbstractPortalStaffItem.StaffPortalRef pending = getPendingPortal(stack);
      if (pending != null) {
         ServerLevel pendingLevel = getLevel(server, pending.dimension());
         if (pendingLevel == null || !isPortalBlock(pendingLevel, pending.pos()) || !isOwnedPortal(stack, pending)) {
            clearPendingPortal(stack);
         }
      }
   }

   private static void repairPendingFromSingleUnlinkedPortal(ServerLevel currentLevel, ItemStack stack) {
      if (!hasPendingPortal(stack)) {
         List<AbstractPortalStaffItem.StaffPortalRef> owned = readOwnedPortals(stack);
         if (owned.size() == 1) {
            AbstractPortalStaffItem.StaffPortalRef ref = owned.get(0);
            if (ref.dimension().equals(currentLevel.dimension().location())) {
               SeamlessPortalData data = SeamlessPortalData.get(currentLevel.getServer());
               if (data.getLinked(currentLevel, ref.pos()) == null) {
                  setPendingPortal(stack, ref);
               }
            }
         }
      }
   }

   private static List<AbstractPortalStaffItem.StaffPortalRef> readOwnedPortals(ItemStack stack) {
      List<AbstractPortalStaffItem.StaffPortalRef> result = new ArrayList<>();
      CompoundTag tag = stack.getOrCreateTag();
      ListTag list = tag.getList("PortalStaffOwnedPortals", 10);

      for (int i = 0; i < list.size(); i++) {
         AbstractPortalStaffItem.StaffPortalRef ref = readRef(list.getCompound(i));
         if (ref != null && !containsRef(result, ref)) {
            result.add(ref);
         }
      }

      return result;
   }

   private static void writeOwnedPortals(ItemStack stack, List<AbstractPortalStaffItem.StaffPortalRef> refs) {
      CompoundTag tag = stack.getOrCreateTag();
      ListTag list = new ListTag();

      for (AbstractPortalStaffItem.StaffPortalRef ref : refs) {
         list.add(writeRef(ref));
      }

      tag.put("PortalStaffOwnedPortals", list);
   }

   private static void addOwnedPortal(ItemStack stack, AbstractPortalStaffItem.StaffPortalRef ref) {
      List<AbstractPortalStaffItem.StaffPortalRef> owned = readOwnedPortals(stack);
      if (!containsRef(owned, ref)) {
         owned.add(ref);
      }

      writeOwnedPortals(stack, owned);
   }

   private static void removeOwnedPortal(ItemStack stack, AbstractPortalStaffItem.StaffPortalRef ref) {
      List<AbstractPortalStaffItem.StaffPortalRef> owned = readOwnedPortals(stack);
      Iterator<AbstractPortalStaffItem.StaffPortalRef> iterator = owned.iterator();

      while (iterator.hasNext()) {
         if (sameRef(iterator.next(), ref)) {
            iterator.remove();
         }
      }

      writeOwnedPortals(stack, owned);
   }

   private static void clearOwnedPortals(ItemStack stack) {
      stack.getOrCreateTag().remove("PortalStaffOwnedPortals");
   }

   private static boolean isOwnedPortal(ItemStack stack, AbstractPortalStaffItem.StaffPortalRef ref) {
      return containsRef(readOwnedPortals(stack), ref);
   }

   private static boolean containsRef(List<AbstractPortalStaffItem.StaffPortalRef> refs, AbstractPortalStaffItem.StaffPortalRef ref) {
      for (AbstractPortalStaffItem.StaffPortalRef existing : refs) {
         if (sameRef(existing, ref)) {
            return true;
         }
      }

      return false;
   }

   private static boolean sameRef(AbstractPortalStaffItem.StaffPortalRef a, AbstractPortalStaffItem.StaffPortalRef b) {
      return a != null && b != null && a.dimension().equals(b.dimension()) && a.pos().equals(b.pos());
   }

   private static boolean hasPendingPortal(ItemStack stack) {
      return stack.getOrCreateTag().contains("PortalStaffPendingDimension");
   }

   private static AbstractPortalStaffItem.StaffPortalRef getPendingPortal(ItemStack stack) {
      CompoundTag tag = stack.getOrCreateTag();
      if (!tag.contains("PortalStaffPendingDimension")) {
         return null;
      } else {
         ResourceLocation dim = ResourceLocation.tryParse(tag.getString("PortalStaffPendingDimension"));
         if (dim == null) {
            clearPendingPortal(stack);
            return null;
         } else {
            return new AbstractPortalStaffItem.StaffPortalRef(
               dim, new BlockPos(tag.getInt("PortalStaffPendingX"), tag.getInt("PortalStaffPendingY"), tag.getInt("PortalStaffPendingZ"))
            );
         }
      }
   }

   private static void setPendingPortal(ItemStack stack, AbstractPortalStaffItem.StaffPortalRef ref) {
      CompoundTag tag = stack.getOrCreateTag();
      tag.putString("PortalStaffPendingDimension", ref.dimension().toString());
      tag.putInt("PortalStaffPendingX", ref.pos().getX());
      tag.putInt("PortalStaffPendingY", ref.pos().getY());
      tag.putInt("PortalStaffPendingZ", ref.pos().getZ());
   }

   private static void clearPendingPortal(ItemStack stack) {
      CompoundTag tag = stack.getOrCreateTag();
      tag.remove("PortalStaffPendingDimension");
      tag.remove("PortalStaffPendingX");
      tag.remove("PortalStaffPendingY");
      tag.remove("PortalStaffPendingZ");
   }

   private static CompoundTag writeRef(AbstractPortalStaffItem.StaffPortalRef ref) {
      CompoundTag tag = new CompoundTag();
      tag.putString("Dimension", ref.dimension().toString());
      tag.putInt("X", ref.pos().getX());
      tag.putInt("Y", ref.pos().getY());
      tag.putInt("Z", ref.pos().getZ());
      return tag;
   }

   private static AbstractPortalStaffItem.StaffPortalRef readRef(CompoundTag tag) {
      ResourceLocation dim = ResourceLocation.tryParse(tag.getString("Dimension"));
      return dim == null ? null : new AbstractPortalStaffItem.StaffPortalRef(dim, new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z")));
   }

   private static record StaffPortalRef(ResourceLocation dimension, BlockPos pos) {
      private StaffPortalRef(ResourceLocation dimension, BlockPos pos) {
         pos = pos.immutable();
         this.dimension = dimension;
         this.pos = pos;
      }
   }
}
