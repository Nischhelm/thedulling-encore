package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.mcreator.thedulling.block.SeamlessPortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class SeamlessPortalManager {
   private static final ResourceLocation PORTAL_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "seamless_portal");

   private SeamlessPortalManager() {
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            SeamlessPortalData data = SeamlessPortalData.get(server);
            boolean changed = false;

            for (ServerLevel level : server.getAllLevels()) {
               for (SeamlessPortalData.PortalRef ref : data.getExpiredTemporaryPortals(level.dimension().location(), level.getGameTime())) {
                  SeamlessPortalData.TemporaryPortal temporary = data.getTemporary(ref);
                  if (temporary == null) {
                     data.removeTemporary(ref);
                     changed = true;
                  } else if (!temporary.destroyBlock() || level.isLoaded(ref.pos())) {
                     data.removeTemporary(ref);
                     if (temporary.unlinkOnExpire()) {
                        data.unlink(ref);
                     }

                     if (temporary.destroyBlock()) {
                        BlockState state = level.getBlockState(ref.pos());
                        if (state.getBlock() instanceof SeamlessPortalBlock) {
                           level.setBlock(ref.pos(), Blocks.AIR.defaultBlockState(), 3);
                        }
                     }

                     data.clearPortalMetadata(ref);
                     changed = true;
                  }
               }
            }

            if (changed) {
               for (ServerLevel level : server.getAllLevels()) {
                  SeamlessPortalNetwork.syncToAllInLevel(level);
               }
            }
         }
      }
   }

   public static SeamlessPortalManager.Result createLinkedPair(ServerLevel level, SeamlessPortalManager.PortalSpec a, SeamlessPortalManager.PortalSpec b) {
      return createLinkedPair(level, a, b, SeamlessPortalManager.Settings.defaults());
   }

   public static SeamlessPortalManager.Result createLinkedPair(
      ServerLevel level, SeamlessPortalManager.PortalSpec a, SeamlessPortalManager.PortalSpec b, SeamlessPortalManager.Settings settings
   ) {
      return createLinkedPortals(level, settings, a, b);
   }

   public static SeamlessPortalManager.Result createLinkedPortals(
      ServerLevel level, SeamlessPortalManager.Settings settings, SeamlessPortalManager.PortalSpec... specs
   ) {
      if (level == null) {
         return SeamlessPortalManager.Result.fail("Level was null.");
      } else {
         if (settings == null) {
            settings = SeamlessPortalManager.Settings.defaults();
         }

         if (specs != null && specs.length >= 2) {
            if (settings.linkMode == SeamlessPortalManager.LinkMode.PAIRWISE_BIDIRECTIONAL && specs.length % 2 != 0) {
               return SeamlessPortalManager.Result.fail("PAIRWISE_BIDIRECTIONAL requires an even number of portal specs.");
            } else {
               List<SeamlessPortalManager.PortalSpec> normalizedSpecs = new ArrayList<>();

               for (SeamlessPortalManager.PortalSpec spec : specs) {
                  if (spec == null) {
                     return SeamlessPortalManager.Result.fail("Portal spec was null.");
                  }

                  normalizedSpecs.add(spec.normalized());
               }

               Block portalBlock = getPortalBlock();
               if (!(portalBlock instanceof SeamlessPortalBlock)) {
                  return SeamlessPortalManager.Result.fail("Could not find registered block: " + PORTAL_ID);
               } else {
                  for (SeamlessPortalManager.PortalSpec spec : normalizedSpecs) {
                     BlockState existing = level.getBlockState(spec.pos());
                     boolean existingPortal = existing.getBlock() instanceof SeamlessPortalBlock;
                     if (!settings.placeBlocks) {
                        if (!existingPortal) {
                           return SeamlessPortalManager.Result.fail(
                              "Expected existing portal at " + spec.pos() + ", but found " + BuiltInRegistries.BLOCK.getKey(existing.getBlock())
                           );
                        }
                     } else {
                        if (!existing.isAir() && !existingPortal && !settings.replaceNonPortalBlocks) {
                           return SeamlessPortalManager.Result.fail("Refused to replace non-portal block at " + spec.pos() + ".");
                        }

                        if (existingPortal && !settings.replaceExistingPortals) {
                           return SeamlessPortalManager.Result.fail("Refused to replace existing portal at " + spec.pos() + ".");
                        }
                     }
                  }

                  SeamlessPortalData data = SeamlessPortalData.get(level.getServer());
                  List<BlockPos> affectedPositions = new ArrayList<>();

                  for (SeamlessPortalManager.PortalSpec specx : normalizedSpecs) {
                     if (settings.clearExistingLinks) {
                        data.unlink(level, specx.pos());
                     }

                     if (settings.placeBlocks) {
                        BlockState state = (BlockState)((BlockState)portalBlock.defaultBlockState().setValue(SeamlessPortalBlock.FACING, specx.facing()))
                           .setValue(SeamlessPortalBlock.ROTATION, specx.rotation());
                        level.setBlock(specx.pos(), state, 3);
                     }

                     affectedPositions.add(specx.pos());
                  }

                  if (settings.linkMode == SeamlessPortalManager.LinkMode.PAIRWISE_BIDIRECTIONAL) {
                     for (int i = 0; i + 1 < normalizedSpecs.size(); i += 2) {
                        data.link(level, normalizedSpecs.get(i).pos(), normalizedSpecs.get(i + 1).pos());
                     }
                  }

                  for (SeamlessPortalManager.PortalSpec specx : normalizedSpecs) {
                     if (settings.durationTicks >= 0L) {
                        long expireAt = level.getGameTime() + settings.durationTicks;
                        data.setTemporary(level, specx.pos(), expireAt, settings.destroyOnExpire, settings.unlinkOnExpire);
                     } else if (settings.clearTemporaryStatusOnCreate) {
                        data.clearTemporary(level, specx.pos());
                     }

                     data.setPrivate(level, specx.pos(), settings.privatePortals);
                  }

                  if (settings.syncClients) {
                     SeamlessPortalNetwork.syncToAllInLevel(level);
                  }

                  return SeamlessPortalManager.Result.success("Created " + normalizedSpecs.size() + " portal(s).", affectedPositions);
               }
            }
         } else {
            return SeamlessPortalManager.Result.fail("At least two portal specs are required.");
         }
      }
   }

   public static SeamlessPortalManager.Result createUnlinkedPortals(
      ServerLevel level, SeamlessPortalManager.Settings settings, SeamlessPortalManager.PortalSpec... specs
   ) {
      if (settings == null) {
         settings = SeamlessPortalManager.Settings.defaults();
      }

      settings.linkMode(SeamlessPortalManager.LinkMode.NONE);
      return createLinkedPortals(level, settings, specs);
   }

   public static boolean destroyPortal(ServerLevel level, BlockPos pos, boolean syncClients) {
      if (level != null && pos != null) {
         SeamlessPortalData data = SeamlessPortalData.get(level.getServer());
         data.unlink(level, pos);
         data.clearTemporary(level, pos);
         data.setPrivate(level, pos, false);
         BlockState state = level.getBlockState(pos);
         if (!(state.getBlock() instanceof SeamlessPortalBlock)) {
            if (syncClients) {
               SeamlessPortalNetwork.syncToAllInLevel(level);
            }

            return false;
         } else {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            if (syncClients) {
               SeamlessPortalNetwork.syncToAllInLevel(level);
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private static Block getPortalBlock() {
      return (Block)BuiltInRegistries.BLOCK.get(PORTAL_ID);
   }

   public static enum LinkMode {
      NONE,
      PAIRWISE_BIDIRECTIONAL;
   }

   public static record PortalSpec(BlockPos pos, Direction facing, Direction rotation) {
      public static SeamlessPortalManager.PortalSpec of(BlockPos pos, Direction facing, Direction rotation) {
         return new SeamlessPortalManager.PortalSpec(pos, facing, rotation);
      }

      public SeamlessPortalManager.PortalSpec normalized() {
         Direction safeFacing = this.facing == null ? Direction.NORTH : this.facing;
         Direction safeRotation = this.rotation;
         if (safeRotation == null || !safeRotation.getAxis().isHorizontal()) {
            safeRotation = Direction.NORTH;
         }

         return new SeamlessPortalManager.PortalSpec(this.pos.immutable(), safeFacing, safeRotation);
      }
   }

   public static record Result(boolean success, String message, List<BlockPos> affectedPositions) {
      public static SeamlessPortalManager.Result success(String message, List<BlockPos> positions) {
         return new SeamlessPortalManager.Result(true, message, Collections.unmodifiableList(new ArrayList<>(positions)));
      }

      public static SeamlessPortalManager.Result fail(String message) {
         return new SeamlessPortalManager.Result(false, message, Collections.emptyList());
      }
   }

   public static final class Settings {
      private boolean placeBlocks = true;
      private boolean replaceExistingPortals = true;
      private boolean replaceNonPortalBlocks = false;
      private boolean clearExistingLinks = true;
      private boolean clearTemporaryStatusOnCreate = true;
      private boolean syncClients = true;
      private boolean privatePortals = false;
      private SeamlessPortalManager.LinkMode linkMode = SeamlessPortalManager.LinkMode.PAIRWISE_BIDIRECTIONAL;
      private long durationTicks = -1L;
      private boolean destroyOnExpire = true;
      private boolean unlinkOnExpire = true;

      private Settings() {
      }

      public static SeamlessPortalManager.Settings defaults() {
         return new SeamlessPortalManager.Settings();
      }

      public static SeamlessPortalManager.Settings temporary(long durationTicks) {
         return defaults().durationTicks(durationTicks).destroyOnExpire(true).unlinkOnExpire(true);
      }

      public SeamlessPortalManager.Settings placeBlocks(boolean value) {
         this.placeBlocks = value;
         return this;
      }

      public SeamlessPortalManager.Settings replaceExistingPortals(boolean value) {
         this.replaceExistingPortals = value;
         return this;
      }

      public SeamlessPortalManager.Settings replaceNonPortalBlocks(boolean value) {
         this.replaceNonPortalBlocks = value;
         return this;
      }

      public SeamlessPortalManager.Settings clearExistingLinks(boolean value) {
         this.clearExistingLinks = value;
         return this;
      }

      public SeamlessPortalManager.Settings clearTemporaryStatusOnCreate(boolean value) {
         this.clearTemporaryStatusOnCreate = value;
         return this;
      }

      public SeamlessPortalManager.Settings syncClients(boolean value) {
         this.syncClients = value;
         return this;
      }

      public SeamlessPortalManager.Settings privatePortals(boolean value) {
         this.privatePortals = value;
         return this;
      }

      public SeamlessPortalManager.Settings linkMode(SeamlessPortalManager.LinkMode value) {
         this.linkMode = value == null ? SeamlessPortalManager.LinkMode.PAIRWISE_BIDIRECTIONAL : value;
         return this;
      }

      public SeamlessPortalManager.Settings durationTicks(long value) {
         this.durationTicks = value;
         return this;
      }

      public SeamlessPortalManager.Settings destroyOnExpire(boolean value) {
         this.destroyOnExpire = value;
         return this;
      }

      public SeamlessPortalManager.Settings unlinkOnExpire(boolean value) {
         this.unlinkOnExpire = value;
         return this;
      }
   }
}
