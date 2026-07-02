package net.mcreator.thedulling;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.mcreator.thedulling.entity.LightningOrbEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class LightningOrbLinkManager {
   private static final int MAX_LINKS_PER_ORB = 2;
   private static final int LINK_DAMAGE_INTERVAL_TICKS = 5;
   private static final float LINK_DAMAGE = 4.0F;
   private static final Map<ResourceKey<Level>, List<LightningOrbLinkManager.OrbLinkIds>> PERSISTENT_LINKS = new HashMap<>();
   private static final Map<ResourceKey<Level>, Set<Integer>> SCANNED_ORBS = new HashMap<>();
   private static final Object LINK_LOCK = new Object();
   private static final TagKey<EntityType<?>> DULL_TYPES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "angelimmune"));
   private static final ResourceKey<DamageType> ELECTRON_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "electron_damage")
   );

   private LightningOrbLinkManager() {
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            for (ServerLevel level : server.getAllLevels()) {
               List<LightningOrbEntity> orbs = collectActiveOrbs(level);
               List<LightningOrbLinkManager.OrbLink> links;
               synchronized (LINK_LOCK) {
                  updatePersistentLinks(level, orbs);
                  if (orbs.size() < 2) {
                     continue;
                  }

                  links = resolvePersistentLinks(level, orbs);
               }

               if (!links.isEmpty() && level.getGameTime() % 5L == 0L) {
                  damageThroughLinks(level, links);
               }
            }
         }
      }
   }

   private static List<LightningOrbEntity> collectActiveOrbs(ServerLevel level) {
      List<LightningOrbEntity> result = new ArrayList<>();

      for (Entity entity : level.getAllEntities()) {
         if (entity instanceof LightningOrbEntity) {
            LightningOrbEntity orb = (LightningOrbEntity)entity;
            if (orb.isActiveOrb()) {
               result.add(orb);
            }
         }
      }

      return result;
   }

   public static List<int[]> buildVisualLinks(List<LightningOrbEntity> orbs) {
      List<int[]> result = new ArrayList<>();
      if (orbs.isEmpty()) {
         return result;
      } else {
         Level level = orbs.get(0).level();
         synchronized (LINK_LOCK) {
            updatePersistentLinks(level, orbs);
            List<LightningOrbLinkManager.OrbLinkIds> links = PERSISTENT_LINKS.get(level.dimension());
            if (links != null && !links.isEmpty()) {
               for (LightningOrbLinkManager.OrbLinkIds link : new ArrayList<>(links)) {
                  if (containsOrbId(orbs, link.aId) && containsOrbId(orbs, link.bId)) {
                     result.add(new int[]{link.aId, link.bId});
                  }
               }

               return result;
            } else {
               return result;
            }
         }
      }
   }

   private static boolean containsOrbId(List<LightningOrbEntity> orbs, int id) {
      for (LightningOrbEntity orb : orbs) {
         if (orb.getId() == id) {
            return true;
         }
      }

      return false;
   }

   private static void updatePersistentLinks(Level level, List<LightningOrbEntity> orbs) {
      ResourceKey<Level> levelKey = level.dimension();
      Set<Integer> activeIds = new HashSet<>();

      for (LightningOrbEntity orb : orbs) {
         if (orb.isActiveOrb()) {
            activeIds.add(orb.getId());
         }
      }

      cleanupDeadOrbData(levelKey, activeIds);
      if (orbs.size() >= 2) {
         Set<Integer> scanned = SCANNED_ORBS.computeIfAbsent(levelKey, key -> new HashSet<>());
         List<LightningOrbLinkManager.OrbLinkIds> links = PERSISTENT_LINKS.computeIfAbsent(levelKey, key -> new ArrayList<>());
         LightningOrbLinkManager.LinkCounter counter = countExistingLinks(links);

         for (LightningOrbEntity orbx : orbs) {
            if (orbx.isActiveOrb()) {
               int orbId = orbx.getId();
               if (!scanned.contains(orbId)) {
                  scanned.add(orbId);
                  if (counter.get(orbId) < 2) {
                     LightningOrbLinkManager.LinkCandidate candidate = findClosestEligibleLink(orbx, orbs, links, counter);
                     if (candidate != null) {
                        int aId = candidate.a.getId();
                        int bId = candidate.b.getId();
                        links.add(new LightningOrbLinkManager.OrbLinkIds(aId, bId));
                        counter.add(aId);
                        counter.add(bId);
                     }
                  }
               }
            }
         }

         if (links.isEmpty()) {
            PERSISTENT_LINKS.remove(levelKey);
         }
      }
   }

   private static void cleanupDeadOrbData(ResourceKey<Level> levelKey, Set<Integer> activeIds) {
      List<LightningOrbLinkManager.OrbLinkIds> links = PERSISTENT_LINKS.get(levelKey);
      if (links != null) {
         links.removeIf(link -> !activeIds.contains(link.aId) || !activeIds.contains(link.bId));
         if (links.isEmpty()) {
            PERSISTENT_LINKS.remove(levelKey);
         }
      }

      Set<Integer> scanned = SCANNED_ORBS.get(levelKey);
      if (scanned != null) {
         scanned.retainAll(activeIds);
         if (scanned.isEmpty()) {
            SCANNED_ORBS.remove(levelKey);
         }
      }
   }

   private static LightningOrbLinkManager.LinkCounter countExistingLinks(List<LightningOrbLinkManager.OrbLinkIds> links) {
      LightningOrbLinkManager.LinkCounter counter = new LightningOrbLinkManager.LinkCounter();

      for (LightningOrbLinkManager.OrbLinkIds link : links) {
         counter.add(link.aId);
         counter.add(link.bId);
      }

      return counter;
   }

   private static LightningOrbLinkManager.LinkCandidate findClosestEligibleLink(
      LightningOrbEntity orb, List<LightningOrbEntity> orbs, List<LightningOrbLinkManager.OrbLinkIds> links, LightningOrbLinkManager.LinkCounter counter
   ) {
      int orbId = orb.getId();
      LightningOrbLinkManager.LinkCandidate best = null;

      for (LightningOrbEntity other : orbs) {
         if (other != orb && other.isActiveOrb()) {
            int otherId = other.getId();
            if (counter.get(orbId) < 2 && counter.get(otherId) < 2 && !alreadyConnectedByExistingLinks(links, orbId, otherId)) {
               double distSqr = orb.getCenterPosition().distanceToSqr(other.getCenterPosition());
               if (best == null || distSqr < best.distanceSqr) {
                  best = new LightningOrbLinkManager.LinkCandidate(orb, other, distSqr);
               }
            }
         }
      }

      return best;
   }

   private static List<LightningOrbLinkManager.OrbLink> resolvePersistentLinks(Level level, List<LightningOrbEntity> orbs) {
      ResourceKey<Level> levelKey = level.dimension();
      Map<Integer, LightningOrbEntity> byId = new HashMap<>();

      for (LightningOrbEntity orb : orbs) {
         if (orb.isActiveOrb()) {
            byId.put(orb.getId(), orb);
         }
      }

      List<LightningOrbLinkManager.OrbLink> result = new ArrayList<>();

      for (LightningOrbLinkManager.OrbLinkIds link : PERSISTENT_LINKS.getOrDefault(levelKey, List.of())) {
         LightningOrbEntity a = byId.get(link.aId);
         LightningOrbEntity b = byId.get(link.bId);
         if (a != null && b != null) {
            result.add(new LightningOrbLinkManager.OrbLink(a, b));
         }
      }

      return result;
   }

   private static boolean alreadyConnectedByExistingLinks(List<LightningOrbLinkManager.OrbLinkIds> links, int startId, int endId) {
      if (startId == endId) {
         return true;
      } else {
         Map<Integer, Set<Integer>> graph = new HashMap<>();

         for (LightningOrbLinkManager.OrbLinkIds link : links) {
            graph.computeIfAbsent(link.aId, key -> new HashSet<>()).add(link.bId);
            graph.computeIfAbsent(link.bId, key -> new HashSet<>()).add(link.aId);
         }

         ArrayDeque<Integer> queue = new ArrayDeque<>();
         Set<Integer> seen = new HashSet<>();
         queue.add(startId);
         seen.add(startId);

         while (!queue.isEmpty()) {
            int current = queue.removeFirst();

            for (int next : graph.getOrDefault(current, Set.of())) {
               if (next == endId) {
                  return true;
               }

               if (seen.add(next)) {
                  queue.addLast(next);
               }
            }
         }

         return false;
      }
   }

   private static void damageThroughLinks(ServerLevel level, List<LightningOrbLinkManager.OrbLink> links) {
      for (LightningOrbLinkManager.OrbLink link : links) {
         if (link.a.isActiveOrb() && link.b.isActiveOrb()) {
            Vec3 start = link.a.getCenterPosition();
            Vec3 end = link.b.getCenterPosition();
            AABB searchBox = makeSegmentBox(start, end).inflate(1.0);

            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, searchBox, targetx -> canLinkDamageTarget(link.a, targetx))) {
               if (target.getBoundingBox().inflate(0.35).clip(start, end).isPresent()) {
                  target.hurt(electronDamage(level, link.a), 4.0F);
               }
            }
         }
      }
   }

   private static boolean canLinkDamageTarget(LightningOrbEntity sourceOrb, LivingEntity target) {
      if (target != null && target.isAlive()) {
         if (target.getType().is(DULL_TYPES)) {
            return false;
         } else {
            Entity owner = sourceOrb.getOwnerServer();
            return owner == null || !target.getUUID().equals(owner.getUUID());
         }
      } else {
         return false;
      }
   }

   private static AABB makeSegmentBox(Vec3 a, Vec3 b) {
      return new AABB(Math.min(a.x, b.x), Math.min(a.y, b.y), Math.min(a.z, b.z), Math.max(a.x, b.x), Math.max(a.y, b.y), Math.max(a.z, b.z));
   }

   private static DamageSource electronDamage(ServerLevel level, LightningOrbEntity directOrb) {
      Entity owner = directOrb.getOwnerServer();
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ELECTRON_DAMAGE), directOrb, owner);
   }

   private static final class LinkCandidate {
      private final LightningOrbEntity a;
      private final LightningOrbEntity b;
      private final double distanceSqr;

      private LinkCandidate(LightningOrbEntity a, LightningOrbEntity b, double distanceSqr) {
         this.a = a;
         this.b = b;
         this.distanceSqr = distanceSqr;
      }
   }

   private static final class LinkCounter {
      private final Map<Integer, Integer> counts = new HashMap<>();

      private int get(int id) {
         return this.counts.getOrDefault(id, 0);
      }

      private void add(int id) {
         this.counts.put(id, this.get(id) + 1);
      }
   }

   private static final class OrbLink {
      private final LightningOrbEntity a;
      private final LightningOrbEntity b;

      private OrbLink(LightningOrbEntity a, LightningOrbEntity b) {
         this.a = a;
         this.b = b;
      }
   }

   private static final class OrbLinkIds {
      private final int aId;
      private final int bId;

      private OrbLinkIds(int aId, int bId) {
         this.aId = aId;
         this.bId = bId;
      }
   }
}
