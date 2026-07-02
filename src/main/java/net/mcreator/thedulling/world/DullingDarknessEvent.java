package net.mcreator.thedulling.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.mcreator.thedulling.InfectionStateData;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling"
)
public class DullingDarknessEvent {
   private static long forcedWindowEndTick = -1L;
   private static final int RADIUS = 16;
   private static final int EVENT_MIN_DELAY = 40000;
   private static final int EVENT_MAX_DELAY = 50000;
   private static final int NYCTO_DELAY_TICKS = 100;
   private static final int NYCTO_DURATION = 100;
   private static final Random RNG = new Random();
   private static long nextEventTick = -1L;
   private static long pendingNyctoTick = -1L;
   private static final List<UUID> pendingNyctoPlayers = new ArrayList<>();

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent e) {
      if (e.phase == Phase.END) {
         if (e.level instanceof ServerLevel sl) {
            if (sl.dimension() == Level.OVERWORLD) {
               long now = sl.getGameTime();
               boolean infection = InfectionStateData.isInfectionActive(sl);
               boolean forced = forcedWindowEndTick > 0L && now <= forcedWindowEndTick;
               if (!infection && !forced) {
                  reset();
               } else {
                  if (pendingNyctoTick > 0L && now >= pendingNyctoTick) {
                     applyNyctophobia(sl.getServer());
                  }

                  if (infection) {
                     if (nextEventTick < 0L) {
                        nextEventTick = now + (long)randBetween(40000, 50000);
                     }

                     if (now >= nextEventTick) {
                        triggerDarkness(sl, now);
                        nextEventTick = now + (long)randBetween(40000, 50000);
                     }
                  }
               }
            }
         }
      }
   }

   private static void triggerDarkness(ServerLevel overworld, long now) {
      pendingNyctoPlayers.clear();
      SoundEvent imposing = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "imposing"));

      for (ServerPlayer sp : overworld.players()) {
         pendingNyctoPlayers.add(sp.getUUID());
         breakLightsAround(overworld, sp);
         if (imposing != null) {
            sp.playNotifySound(imposing, SoundSource.MASTER, 1.0F, 1.0F);
         }
      }

      pendingNyctoTick = now + 100L;
   }

   private static void applyNyctophobia(MinecraftServer server) {
      if (server == null) {
         pendingNyctoTick = -1L;
         pendingNyctoPlayers.clear();
      } else {
         for (UUID id : pendingNyctoPlayers) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null) {
               sp.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.NYCTOPHOBIA.get(), 100, 0, false, true, true));
            }
         }

         pendingNyctoTick = -1L;
         pendingNyctoPlayers.clear();
      }
   }

   private static void breakLightsAround(ServerLevel level, ServerPlayer player) {
      BlockPos center = player.blockPosition();
      int r = 16;
      int r2 = r * r;
      MutableBlockPos mp = new MutableBlockPos();

      for (int dy = -r; dy <= r; dy++) {
         for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
               if (dx * dx + dy * dy + dz * dz <= r2) {
                  mp.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                  BlockState state = level.getBlockState(mp);
                  if (!state.isAir()) {
                     Block b = state.getBlock();
                     if (b instanceof CampfireBlock) {
                        if (state.hasProperty(CampfireBlock.LIT) && (Boolean)state.getValue(CampfireBlock.LIT)) {
                           level.levelEvent(null, 1009, mp, 0);
                           level.setBlock(mp, (BlockState)state.setValue(CampfireBlock.LIT, false), 3);
                        }
                     } else if (isBreakableLight(state, b)) {
                        level.destroyBlock(mp, false);
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isBreakableLight(BlockState state, Block b) {
      if (b == Blocks.TORCH || b == Blocks.WALL_TORCH || b == Blocks.SOUL_TORCH || b == Blocks.SOUL_WALL_TORCH) {
         return true;
      } else if (state.is(BlockTags.CANDLES)) {
         return true;
      } else {
         return b == Blocks.LANTERN || b == Blocks.SOUL_LANTERN ? true : b == Blocks.FIRE || b == Blocks.SOUL_FIRE;
      }
   }

   public static void triggerNow(ServerLevel overworld) {
      if (overworld != null) {
         if (overworld.dimension() == Level.OVERWORLD) {
            long now = overworld.getGameTime();
            forcedWindowEndTick = now + 100L + 40L;
            triggerDarkness(overworld, now);
         }
      }
   }

   private static void reset() {
      nextEventTick = -1L;
      pendingNyctoTick = -1L;
      pendingNyctoPlayers.clear();
      forcedWindowEndTick = -1L;
   }

   private static int randBetween(int a, int b) {
      return a + RNG.nextInt(b - a + 1);
   }
}
