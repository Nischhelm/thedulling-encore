package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class VengeanceRitualManager {
   private static final int RADIUS = 64;
   private static final int CELL_SIZE = 16;
   private static final int CELLS_PER_TICK = 8;
   private static final TagKey<EntityType<?>> STONY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "stony"));
   private static final Map<ResourceKey<Level>, List<VengeanceRitualManager.Job>> ACTIVE = new HashMap<>();
   private static final List<VengeanceRitualManager.CellOffset> ORDERED_CELLS = buildCells();

   public static void start(ServerLevel level, BlockPos center, Player player) {
      ACTIVE.computeIfAbsent(level.dimension(), k -> new ArrayList<>()).add(new VengeanceRitualManager.Job(center.immutable(), player.getUUID()));
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel sl) {
            List<VengeanceRitualManager.Job> jobs = ACTIVE.get(sl.dimension());
            if (jobs != null && !jobs.isEmpty()) {
               for (int i = jobs.size() - 1; i >= 0; i--) {
                  if (jobs.get(i).tick(sl)) {
                     jobs.remove(i);
                  }
               }

               if (jobs.isEmpty()) {
                  ACTIVE.remove(sl.dimension());
               }
            }
         }
      }
   }

   private static void processCell(ServerLevel level, BlockPos center, VengeanceRitualManager.CellOffset off, UUID playerId, HashSet<UUID> struck) {
      int minX = center.getX() + off.minDx;
      int minY = center.getY() + off.minDy;
      int minZ = center.getZ() + off.minDz;
      int maxX = minX + 16;
      int maxY = minY + 16;
      int maxZ = minZ + 16;
      AABB box = new AABB((double)minX, (double)minY, (double)minZ, (double)maxX, (double)maxY, (double)maxZ);
      double cx = (double)center.getX() + 0.5;
      double cy = (double)center.getY() + 0.5;
      double cz = (double)center.getZ() + 0.5;
      double r2 = 4096.0;
      ServerPlayer cause = level.getServer().getPlayerList().getPlayer(playerId);

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ent -> ent.isAlive() && ent.getType().is(STONY_TAG))) {
         if (!struck.contains(e.getUUID()) && !(e.distanceToSqr(cx, cy, cz) > r2)) {
            struck.add(e.getUUID());
            LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
               bolt.moveTo(e.getX(), e.getY(), e.getZ());
               if (cause != null) {
                  bolt.setCause(cause);
               }

               level.addFreshEntity(bolt);
            }
         }
      }
   }

   private static List<VengeanceRitualManager.CellOffset> buildCells() {
      List<VengeanceRitualManager.CellOffset> list = new ArrayList<>();
      int maxIndex = 5;

      for (int ix = -maxIndex; ix <= maxIndex; ix++) {
         for (int iy = -maxIndex; iy <= maxIndex; iy++) {
            for (int iz = -maxIndex; iz <= maxIndex; iz++) {
               int minDx = ix * 16 - 8;
               int minDy = iy * 16 - 8;
               int minDz = iz * 16 - 8;
               double centerDx = (double)minDx + 8.0;
               double centerDy = (double)minDy + 8.0;
               double centerDz = (double)minDz + 8.0;
               double dist2 = centerDx * centerDx + centerDy * centerDy + centerDz * centerDz;
               list.add(new VengeanceRitualManager.CellOffset(minDx, minDy, minDz, dist2));
            }
         }
      }

      list.sort(Comparator.comparingDouble(a -> a.dist2));
      return list;
   }

   private static final class CellOffset {
      private final int minDx;
      private final int minDy;
      private final int minDz;
      private final double dist2;

      private CellOffset(int minDx, int minDy, int minDz, double dist2) {
         this.minDx = minDx;
         this.minDy = minDy;
         this.minDz = minDz;
         this.dist2 = dist2;
      }
   }

   private static final class Job {
      private final BlockPos center;
      private final UUID playerId;
      private final HashSet<UUID> struck = new HashSet<>();
      private int cellIndex = 0;

      private Job(BlockPos center, UUID playerId) {
         this.center = center;
         this.playerId = playerId;
      }

      private boolean tick(ServerLevel level) {
         for (int processed = 0; this.cellIndex < VengeanceRitualManager.ORDERED_CELLS.size() && processed < 8; processed++) {
            VengeanceRitualManager.CellOffset off = VengeanceRitualManager.ORDERED_CELLS.get(this.cellIndex++);
            VengeanceRitualManager.processCell(level, this.center, off, this.playerId, this.struck);
         }

         return this.cellIndex >= VengeanceRitualManager.ORDERED_CELLS.size();
      }
   }
}
