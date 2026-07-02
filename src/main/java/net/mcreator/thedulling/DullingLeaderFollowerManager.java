package net.mcreator.thedulling;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.entity.InjectorEntity;
import net.mcreator.thedulling.entity.KaiserEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class DullingLeaderFollowerManager {
   private static final TagKey<EntityType<?>> TIER_FOUR_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "tier_four"));
   private static final TagKey<EntityType<?>> TIER_THREE_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "tier_three"));
   private static final TagKey<EntityType<?>> TIER_TWO_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "tier_two"));
   private static final TagKey<EntityType<?>> STATIONARY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("dullingcap", "stationary"));
   private static final TagKey<EntityType<?>> DEFENSE_OBJECTIVE_TAG = TagKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "defense_objective")
   );
   private static final ResourceLocation PROPHET_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "prophet");
   private static final ResourceLocation STAIN_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "stain");
   private static final ResourceLocation PROBE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "probe");
   private static final int REFRESH_INTERVAL_TICKS = 40;
   private static final int DANCE_REFRESH_INTERVAL_TICKS = 10;
   private static final int INACCESSIBLE_DANCE_TARGET_RETRY_TICKS = 80;
   private static final double KAISER_DANCE_LINK_RADIUS = 16.0;
   private static final double KAISER_DANCE_BASE_PADDING = 3.0;
   private static final Map<ResourceKey<Level>, DullingLeaderFollowerManager.LevelState> STATES = new HashMap<>();

   private static DullingLeaderFollowerManager.LevelState stateFor(Level level) {
      return STATES.computeIfAbsent(level.dimension(), key -> new DullingLeaderFollowerManager.LevelState());
   }

   public static boolean hasLeaderTag(Entity entity) {
      if (entity != null && entity.getType() != null) {
         return !entity.getType().is(TIER_FOUR_TAG) && !entity.getType().is(TIER_THREE_TAG) && !entity.getType().is(TIER_TWO_TAG)
            ? entity.getTags().contains("thedulling:tier_four")
               || entity.getTags().contains("thedulling:tier_three")
               || entity.getTags().contains("thedulling:tier_two")
            : true;
      } else {
         return false;
      }
   }

   public static boolean hasStationaryTag(Entity entity) {
      if (entity != null && entity.getType() != null) {
         return entity.getType().is(STATIONARY_TAG) ? true : entity.getTags().contains("dullingcap:stationary");
      } else {
         return false;
      }
   }

   public static boolean isViableLeader(Entity entity) {
      if (entity instanceof LivingEntity living && living.isAlive() && hasLeaderTag(entity) && !hasStationaryTag(entity)) {
         return true;
      }

      return false;
   }

   public static boolean hasInherentDefenseObjectiveType(Entity entity) {
      if (entity != null && entity.getType() != null) {
         if (entity.getType().is(DEFENSE_OBJECTIVE_TAG)) {
            return true;
         } else {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
            return PROPHET_ID.equals(id) || STAIN_ID.equals(id) || PROBE_ID.equals(id) || entity.getTags().contains("thedulling:defense_objective");
         }
      } else {
         return false;
      }
   }

   public static boolean isInherentDefenseObjective(Entity entity) {
      if (entity instanceof LivingEntity living && living.isAlive() && !living.isRemoved() && hasInherentDefenseObjectiveType(entity)) {
         return true;
      }

      return false;
   }

   public static boolean isDefenseObjective(Entity entity) {
      return isInherentDefenseObjective(entity) || isProcessingInjector(entity);
   }

   public static int getViableLeaderCount(ServerLevel level) {
      refreshIfNeeded(level);
      return stateFor(level).viableLeaders.size();
   }

   public static int getFollowerCount(ServerLevel level, Entity leader) {
      if (level != null && leader != null) {
         refreshIfNeeded(level);
         Set<UUID> followers = stateFor(level).followersByLeader.get(leader.getUUID());
         return followers == null ? 0 : followers.size();
      } else {
         return 0;
      }
   }

   public static UUID getRegisteredLeaderUUID(Mob follower) {
      if (follower == null) {
         return null;
      } else {
         DullingLeaderFollowerManager.LevelState state = stateFor(follower.level());
         return state.leaderByFollower.get(follower.getUUID());
      }
   }

   public static Entity getRegisteredLeader(Mob follower) {
      if (follower != null && follower.level() instanceof ServerLevel serverLevel) {
         UUID leaderId = getRegisteredLeaderUUID(follower);
         return leaderId == null ? null : serverLevel.getEntity(leaderId);
      } else {
         return null;
      }
   }

   public static boolean isFollowerAssignedTo(Mob follower, Entity leader) {
      if (follower != null && leader != null) {
         UUID currentLeader = getRegisteredLeaderUUID(follower);
         return currentLeader != null && currentLeader.equals(leader.getUUID());
      } else {
         return false;
      }
   }

   public static void registerFollower(Mob follower, LivingEntity leader) {
      if (follower != null && leader != null && follower.level() == leader.level()) {
         unregisterKaiserDanceFollowerOnly(follower, true);
         DullingLeaderFollowerManager.LevelState state = stateFor(follower.level());
         UUID followerId = follower.getUUID();
         UUID newLeaderId = leader.getUUID();
         UUID oldLeaderId = state.leaderByFollower.put(followerId, newLeaderId);
         if (oldLeaderId != null && !oldLeaderId.equals(newLeaderId)) {
            Set<UUID> oldSet = state.followersByLeader.get(oldLeaderId);
            if (oldSet != null) {
               oldSet.remove(followerId);
               if (oldSet.isEmpty()) {
                  state.followersByLeader.remove(oldLeaderId);
               }
            }
         }

         state.followersByLeader.computeIfAbsent(newLeaderId, key -> new HashSet<>()).add(followerId);
         if (isViableLeader(leader)) {
            state.viableLeaders.add(newLeaderId);
         }
      }
   }

   public static void unregisterFollower(Mob follower) {
      if (follower != null) {
         unregisterNormalFollowerOnly(follower);
         unregisterKaiserDanceFollowerOnly(follower, true);
      }
   }

   private static void unregisterNormalFollowerOnly(Mob follower) {
      DullingLeaderFollowerManager.LevelState state = stateFor(follower.level());
      UUID followerId = follower.getUUID();
      UUID oldLeaderId = state.leaderByFollower.remove(followerId);
      if (oldLeaderId != null) {
         Set<UUID> oldSet = state.followersByLeader.get(oldLeaderId);
         if (oldSet != null) {
            oldSet.remove(followerId);
            if (oldSet.isEmpty()) {
               state.followersByLeader.remove(oldLeaderId);
            }
         }
      }
   }

   public static void refreshIfNeeded(ServerLevel level) {
      if (level != null) {
         DullingLeaderFollowerManager.LevelState state = stateFor(level);
         long now = level.getGameTime();
         if (state.lastRefreshTick != Long.MIN_VALUE && now - state.lastRefreshTick < 40L) {
            refreshKaiserDanceSessionsIfNeeded(level);
         } else {
            state.lastRefreshTick = now;
            state.viableLeaders.clear();

            for (Entity entity : level.getAllEntities()) {
               if (isViableLeader(entity)) {
                  state.viableLeaders.add(entity.getUUID());
               }
            }

            cleanupFollowerData(level, state);
            refreshKaiserDanceSessionsIfNeeded(level);
         }
      }
   }

   private static void cleanupFollowerData(ServerLevel level, DullingLeaderFollowerManager.LevelState state) {
      Iterator<Entry<UUID, UUID>> it = state.leaderByFollower.entrySet().iterator();

      while (it.hasNext()) {
         Entry<UUID, UUID> entry = it.next();
         Entity follower = level.getEntity(entry.getKey());
         Entity leader = level.getEntity(entry.getValue());
         if (!(follower instanceof Mob) || follower.isRemoved() || !follower.isAlive() || !isValidFollowAnchor(leader)) {
            it.remove();
         }
      }

      state.followersByLeader.clear();

      for (Entry<UUID, UUID> entry : state.leaderByFollower.entrySet()) {
         state.followersByLeader.computeIfAbsent(entry.getValue(), key -> new HashSet<>()).add(entry.getKey());
      }
   }

   public static LivingEntity chooseLeaderFor(Mob follower, double searchRadius) {
      if (follower != null && follower.level() instanceof ServerLevel serverLevel) {
         refreshIfNeeded(serverLevel);
         double radius = Math.max(1.0, searchRadius);
         double radiusSqr = radius * radius;
         AABB searchBox = follower.getBoundingBox().inflate(radius);
         List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(
            LivingEntity.class, searchBox, entity -> entity != follower && isViableLeader(entity) && follower.distanceToSqr(entity) <= radiusSqr
         );
         if (candidates.isEmpty()) {
            return null;
         } else {
            LivingEntity best = null;
            int bestCount = Integer.MAX_VALUE;
            double bestDistance = Double.MAX_VALUE;

            for (LivingEntity candidate : candidates) {
               int count = getFollowerCount(serverLevel, candidate);
               if (isFollowerAssignedTo(follower, candidate)) {
                  count = Math.max(0, count - 1);
               }

               double dist = follower.distanceToSqr(candidate);
               if (best == null || count < bestCount || count == bestCount && dist < bestDistance) {
                  best = candidate;
                  bestCount = count;
                  bestDistance = dist;
               }
            }

            return best;
         }
      } else {
         return null;
      }
   }

   public static LivingEntity chooseDefenseObjectiveToProtect(Mob follower, double searchRadius) {
      if (follower != null && follower.level() instanceof ServerLevel serverLevel) {
         refreshIfNeeded(serverLevel);
         double radius = Math.max(1.0, searchRadius);
         double radiusSqr = radius * radius;
         AABB searchBox = follower.getBoundingBox().inflate(radius);
         List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(
            LivingEntity.class, searchBox, entity -> entity != follower && isDefenseObjective(entity) && follower.distanceToSqr(entity) <= radiusSqr
         );
         if (candidates.isEmpty()) {
            return null;
         } else {
            LivingEntity best = null;
            int bestCount = Integer.MAX_VALUE;
            double bestDistance = Double.MAX_VALUE;

            for (LivingEntity candidate : candidates) {
               int count = getFollowerCount(serverLevel, candidate);
               if (isFollowerAssignedTo(follower, candidate)) {
                  count = Math.max(0, count - 1);
               }

               double dist = follower.distanceToSqr(candidate);
               if (best == null || count < bestCount || count == bestCount && dist < bestDistance) {
                  best = candidate;
                  bestCount = count;
                  bestDistance = dist;
               }
            }

            return best;
         }
      } else {
         return null;
      }
   }

   public static List<LivingEntity> getKnownViableLeaders(ServerLevel level) {
      refreshIfNeeded(level);
      List<LivingEntity> leaders = new ArrayList<>();
      DullingLeaderFollowerManager.LevelState state = stateFor(level);

      for (UUID uuid : state.viableLeaders) {
         Entity entity = level.getEntity(uuid);
         if (entity instanceof LivingEntity) {
            LivingEntity living = (LivingEntity)entity;
            if (isViableLeader(living)) {
               leaders.add(living);
            }
         }
      }

      return leaders;
   }

   public static List<Mob> getRegisteredFollowers(ServerLevel level, LivingEntity leader) {
      List<Mob> followers = new ArrayList<>();
      if (level != null && leader != null) {
         refreshIfNeeded(level);
         DullingLeaderFollowerManager.LevelState state = stateFor(level);
         Set<UUID> followerIds = state.followersByLeader.get(leader.getUUID());
         if (followerIds != null && !followerIds.isEmpty()) {
            for (UUID followerId : followerIds) {
               Entity entity = level.getEntity(followerId);
               if (entity instanceof Mob) {
                  Mob mob = (Mob)entity;
                  if (mob.isAlive() && !mob.isRemoved()) {
                     followers.add(mob);
                  }
               }
            }

            followers.sort((a, b) -> a.getUUID().compareTo(b.getUUID()));
            return followers;
         } else {
            return followers;
         }
      } else {
         return followers;
      }
   }

   public static int getRegisteredFollowerIndex(ServerLevel level, Mob follower, LivingEntity leader) {
      if (level != null && follower != null && leader != null) {
         List<Mob> followers = getRegisteredFollowers(level, leader);

         for (int i = 0; i < followers.size(); i++) {
            if (followers.get(i).getUUID().equals(follower.getUUID())) {
               return i;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   public static boolean isValidFollowAnchor(Entity entity) {
      return isViableLeader(entity) || isDefenseObjective(entity);
   }

   public static boolean isProcessingInjector(Entity entity) {
      if (entity instanceof InjectorEntity injector && injector.isAlive() && !injector.isRemoved() && injector.isProcessingGenetics()) {
         return true;
      }

      return false;
   }

   public static LivingEntity chooseProcessingInjectorToProtect(Mob follower, double searchRadius) {
      if (follower != null && follower.level() instanceof ServerLevel serverLevel) {
         double radius = Math.max(1.0, searchRadius);
         double radiusSqr = radius * radius;
         List<InjectorEntity> injectors = serverLevel.getEntitiesOfClass(
            InjectorEntity.class,
            follower.getBoundingBox().inflate(radius),
            injector -> injector != follower && isProcessingInjector(injector) && follower.distanceToSqr(injector) <= radiusSqr
         );
         return (LivingEntity)injectors.stream().min((a, b) -> Double.compare(follower.distanceToSqr(a), follower.distanceToSqr(b))).orElse(null);
      } else {
         return null;
      }
   }

   public static LivingEntity getInjectorProtectionTarget(Mob protector, LivingEntity injectorLeader, double searchRadius) {
      return protector != null && injectorLeader instanceof InjectorEntity
         ? getDefenseObjectiveProtectionTarget(protector, injectorLeader, searchRadius)
         : null;
   }

   public static LivingEntity getDefenseObjectiveProtectionTarget(Mob protector, LivingEntity defenseObjective, double searchRadius) {
      if (protector != null && defenseObjective != null && isDefenseObjective(defenseObjective)) {
         if (defenseObjective instanceof InjectorEntity injector) {
            LivingEntity remembered = injector.getProcessingProtectorTarget();
            if (isValidCopiedTarget(protector, remembered)) {
               return remembered;
            }
         }

         double radius = Math.max(1.0, searchRadius);
         double radiusSqr = radius * radius;
         List<LivingEntity> threats = defenseObjective.level()
            .getEntitiesOfClass(
               LivingEntity.class,
               defenseObjective.getBoundingBox().inflate(radius),
               entity -> {
                  if (entity != protector
                     && entity != defenseObjective
                     && entity.isAlive()
                     && defenseObjective.distanceToSqr(entity) <= radiusSqr
                     && isValidCopiedTarget(protector, entity)
                     && entity instanceof Mob threatMob
                     && threatMob.getTarget() == defenseObjective) {
                     return true;
                  }

                  return false;
               }
            );
         return threats.stream().min((a, b) -> Double.compare(defenseObjective.distanceToSqr(a), defenseObjective.distanceToSqr(b))).orElse(null);
      } else {
         return null;
      }
   }

   public static boolean isValidCopiedTarget(Mob follower, LivingEntity target) {
      if (follower == null || target == null) {
         return false;
      } else if (!target.isAlive()) {
         return false;
      } else if (target == follower) {
         return false;
      } else if (target.getType() == follower.getType()) {
         return false;
      } else {
         if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         if (NoTargetNamespaceData.isEntityBlocked(follower.level(), target)) {
            return false;
         } else {
            if (target instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
               return false;
            }

            return target.getAttributes() != null
                  && ThedullingModAttributes.DULL != null
                  && ThedullingModAttributes.DULL.get() != null
                  && target.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               ? target.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
               : true;
         }
      }
   }

   private static void refreshKaiserDanceSessionsIfNeeded(ServerLevel level) {
      if (level != null) {
         DullingLeaderFollowerManager.LevelState state = stateFor(level);
         long now = level.getGameTime();
         if (state.lastDanceRefreshTick != Long.MIN_VALUE && now - state.lastDanceRefreshTick < 10L) {
            cleanupKaiserDanceData(level, state);
         } else {
            state.lastDanceRefreshTick = now;
            state.kaiserDanceSessions.clear();
            List<KaiserEntity> dancers = new ArrayList<>();

            for (Entity entity : level.getAllEntities()) {
               if (entity instanceof KaiserEntity) {
                  KaiserEntity kaiser = (KaiserEntity)entity;
                  if (kaiser.isAlive() && !kaiser.isRemoved() && kaiser.isDancing()) {
                     dancers.add(kaiser);
                  }
               }
            }

            Set<UUID> seen = new HashSet<>();

            for (KaiserEntity start : dancers) {
               if (seen.add(start.getUUID())) {
                  List<KaiserEntity> group = new ArrayList<>();
                  ArrayDeque<KaiserEntity> queue = new ArrayDeque<>();
                  queue.add(start);

                  while (!queue.isEmpty()) {
                     KaiserEntity current = queue.removeFirst();
                     group.add(current);
                     AABB box = current.getBoundingBox().inflate(16.0);

                     for (KaiserEntity kaiser : level.getEntitiesOfClass(
                        KaiserEntity.class, box, kaiserx -> kaiserx.isAlive() && !kaiserx.isRemoved() && kaiserx.isDancing()
                     )) {
                        if (seen.add(kaiser.getUUID())) {
                           queue.addLast(kaiser);
                        }
                     }
                  }

                  DullingLeaderFollowerManager.KaiserDanceSession session = buildDanceSession(group);
                  if (session != null) {
                     state.kaiserDanceSessions.put(session.sessionId, session);
                  }
               }
            }

            cleanupKaiserDanceData(level, state);
         }
      }
   }

   private static DullingLeaderFollowerManager.KaiserDanceSession buildDanceSession(List<KaiserEntity> group) {
      if (group != null && !group.isEmpty()) {
         double x = 0.0;
         double y = 0.0;
         double z = 0.0;
         List<UUID> ids = new ArrayList<>();

         for (KaiserEntity kaiser : group) {
            x += kaiser.getX();
            y += kaiser.getY();
            z += kaiser.getZ();
            ids.add(kaiser.getUUID());
         }

         ids.sort(UUID::compareTo);
         Vec3 center = new Vec3(x / (double)group.size(), y / (double)group.size(), z / (double)group.size());
         double enclosing = 0.0;

         for (KaiserEntity kaiser : group) {
            double dx = kaiser.getX() - center.x;
            double dz = kaiser.getZ() - center.z;
            double dist = Math.sqrt(dx * dx + dz * dz);
            enclosing = Math.max(enclosing, dist + (double)kaiser.getBbWidth() * 0.5);
         }

         enclosing += 3.0;
         return new DullingLeaderFollowerManager.KaiserDanceSession(ids.get(0), center, enclosing, ids);
      } else {
         return null;
      }
   }

   private static void cleanupKaiserDanceData(ServerLevel level, DullingLeaderFollowerManager.LevelState state) {
      Set<UUID> validSessions = state.kaiserDanceSessions.keySet();
      Iterator<Entry<UUID, UUID>> followerIt = state.danceSessionByFollower.entrySet().iterator();

      while (followerIt.hasNext()) {
         Entry<UUID, UUID> entry = followerIt.next();
         Entity follower = level.getEntity(entry.getKey());
         if (!(follower instanceof Mob) || follower.isRemoved() || !follower.isAlive() || !validSessions.contains(entry.getValue())) {
            followerIt.remove();
         }
      }

      state.followersByDanceSession.clear();

      for (Entry<UUID, UUID> entry : state.danceSessionByFollower.entrySet()) {
         state.followersByDanceSession.computeIfAbsent(entry.getValue(), key -> new HashSet<>()).add(entry.getKey());
      }

      cleanupKaiserDanceTargetAssignments(level, state);
   }

   private static void cleanupKaiserDanceTargetAssignments(ServerLevel level, DullingLeaderFollowerManager.LevelState state) {
      Iterator<Entry<UUID, UUID>> it = state.danceAttackerByTarget.entrySet().iterator();

      while (it.hasNext()) {
         UUID attackerId;
         boolean var10000;
         label44: {
            Entry<UUID, UUID> entry = it.next();
            UUID targetId = entry.getKey();
            attackerId = entry.getValue();
            Entity target = level.getEntity(targetId);
            Entity attacker = level.getEntity(attackerId);
            if (target instanceof LivingEntity livingTarget
               && livingTarget.isAlive()
               && attacker instanceof Mob attackerMob
               && attackerMob.isAlive()
               && !attackerMob.isRemoved()
               && state.danceSessionByFollower.containsKey(attackerId)
               && isValidCopiedTarget(attackerMob, livingTarget)) {
               var10000 = true;
               break label44;
            }

            var10000 = false;
         }

         boolean valid = var10000;
         if (!valid) {
            it.remove();
            state.danceTargetByAttacker.remove(attackerId);
         }
      }

      Iterator<Entry<UUID, UUID>> reverseIt = state.danceTargetByAttacker.entrySet().iterator();

      while (reverseIt.hasNext()) {
         Entry<UUID, UUID> entry = reverseIt.next();
         UUID attackerIdx = entry.getKey();
         UUID targetId = entry.getValue();
         if (!state.danceAttackerByTarget.containsKey(targetId) || !state.danceAttackerByTarget.get(targetId).equals(attackerIdx)) {
            reverseIt.remove();
         }
      }

      long now = level.getGameTime();
      state.inaccessibleDanceTargetsUntil.entrySet().removeIf(entry -> entry.getValue() <= now);
   }

   public static DullingLeaderFollowerManager.KaiserDanceSession chooseKaiserDanceSession(Mob follower, double searchRadius) {
      if (follower != null && follower.level() instanceof ServerLevel level) {
         refreshKaiserDanceSessionsIfNeeded(level);
         double var15 = Math.max(1.0, searchRadius);
         DullingLeaderFollowerManager.KaiserDanceSession best = null;
         double bestScore = Double.MAX_VALUE;

         for (DullingLeaderFollowerManager.KaiserDanceSession session : stateFor(level).kaiserDanceSessions.values()) {
            double dist = follower.position().distanceTo(session.center);
            double score = Math.max(0.0, dist - session.enclosingRadius);
            if (score <= var15 && score < bestScore) {
               best = session;
               bestScore = score;
            }
         }

         return best;
      } else {
         return null;
      }
   }

   public static DullingLeaderFollowerManager.KaiserDanceSession getKaiserDanceSession(ServerLevel level, UUID sessionId) {
      if (level != null && sessionId != null) {
         refreshKaiserDanceSessionsIfNeeded(level);
         return stateFor(level).kaiserDanceSessions.get(sessionId);
      } else {
         return null;
      }
   }

   public static boolean isValidKaiserDanceSession(ServerLevel level, DullingLeaderFollowerManager.KaiserDanceSession session) {
      return level != null && session != null && getKaiserDanceSession(level, session.sessionId) != null;
   }

   public static void registerKaiserDanceFollower(Mob follower, DullingLeaderFollowerManager.KaiserDanceSession session) {
      if (follower != null && session != null) {
         unregisterNormalFollowerOnly(follower);
         DullingLeaderFollowerManager.LevelState state = stateFor(follower.level());
         UUID followerId = follower.getUUID();
         UUID newSessionId = session.sessionId;
         UUID oldSessionId = state.danceSessionByFollower.put(followerId, newSessionId);
         if (oldSessionId != null && !oldSessionId.equals(newSessionId)) {
            Set<UUID> oldSet = state.followersByDanceSession.get(oldSessionId);
            if (oldSet != null) {
               oldSet.remove(followerId);
               if (oldSet.isEmpty()) {
                  state.followersByDanceSession.remove(oldSessionId);
               }
            }

            releaseKaiserDanceTurnTarget(follower, null, false);
         }

         state.followersByDanceSession.computeIfAbsent(newSessionId, key -> new HashSet<>()).add(followerId);
      }
   }

   private static void unregisterKaiserDanceFollowerOnly(Mob follower, boolean releaseTarget) {
      if (follower != null) {
         DullingLeaderFollowerManager.LevelState state = stateFor(follower.level());
         UUID followerId = follower.getUUID();
         UUID oldSessionId = state.danceSessionByFollower.remove(followerId);
         if (oldSessionId != null) {
            Set<UUID> oldSet = state.followersByDanceSession.get(oldSessionId);
            if (oldSet != null) {
               oldSet.remove(followerId);
               if (oldSet.isEmpty()) {
                  state.followersByDanceSession.remove(oldSessionId);
               }
            }
         }

         if (releaseTarget) {
            releaseKaiserDanceTurnTarget(follower, null, false);
         }
      }
   }

   public static List<Mob> getRegisteredKaiserDanceFollowers(ServerLevel level, DullingLeaderFollowerManager.KaiserDanceSession session) {
      List<Mob> followers = new ArrayList<>();
      if (level != null && session != null) {
         refreshKaiserDanceSessionsIfNeeded(level);
         DullingLeaderFollowerManager.LevelState state = stateFor(level);
         Set<UUID> followerIds = state.followersByDanceSession.get(session.sessionId);
         if (followerIds != null && !followerIds.isEmpty()) {
            for (UUID followerId : followerIds) {
               Entity entity = level.getEntity(followerId);
               if (entity instanceof Mob) {
                  Mob mob = (Mob)entity;
                  if (mob.isAlive() && !mob.isRemoved()) {
                     followers.add(mob);
                  }
               }
            }

            followers.sort((a, b) -> a.getUUID().compareTo(b.getUUID()));
            return followers;
         } else {
            return followers;
         }
      } else {
         return followers;
      }
   }

   public static int getRegisteredKaiserDanceFollowerIndex(ServerLevel level, Mob follower, DullingLeaderFollowerManager.KaiserDanceSession session) {
      if (level != null && follower != null && session != null) {
         List<Mob> followers = getRegisteredKaiserDanceFollowers(level, session);

         for (int i = 0; i < followers.size(); i++) {
            if (followers.get(i).getUUID().equals(follower.getUUID())) {
               return i;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   public static LivingEntity claimKaiserDanceTurnTarget(Mob follower, DullingLeaderFollowerManager.KaiserDanceSession session, double searchRadius) {
      if (follower != null && session != null && follower.level() instanceof ServerLevel level) {
         refreshKaiserDanceSessionsIfNeeded(level);
         DullingLeaderFollowerManager.LevelState var20 = stateFor(level);
         cleanupKaiserDanceTargetAssignments(level, var20);
         UUID followerId = follower.getUUID();
         UUID currentTargetId = var20.danceTargetByAttacker.get(followerId);
         if (currentTargetId != null) {
            if (level.getEntity(currentTargetId) instanceof LivingEntity living
               && isValidCopiedTarget(follower, living)
               && isTargetNearDanceSession(living, session, searchRadius)
               && !isDanceTargetTemporarilyInaccessible(level, living)) {
               return living;
            }

            releaseKaiserDanceTurnTarget(follower, null, false);
         }

         double radius = Math.max(1.0, searchRadius);
         double boxRadius = radius + session.enclosingRadius;
         AABB searchBox = new AABB(
            session.center.x - boxRadius,
            session.center.y - boxRadius,
            session.center.z - boxRadius,
            session.center.x + boxRadius,
            session.center.y + boxRadius,
            session.center.z + boxRadius
         );
         List<LivingEntity> candidates = level.getEntitiesOfClass(
            LivingEntity.class,
            searchBox,
            targetx -> targetx != follower
                  && isValidCopiedTarget(follower, targetx)
                  && isTargetNearDanceSession(targetx, session, searchRadius)
                  && !isDanceTargetTemporarilyInaccessible(level, targetx)
         );
         if (candidates.isEmpty()) {
            return null;
         } else {
            candidates.sort(Comparator.comparingDouble(targetx -> targetx.position().distanceToSqr(session.center)));

            for (LivingEntity target : candidates) {
               UUID targetId = target.getUUID();
               UUID currentAttackerId = var20.danceAttackerByTarget.get(targetId);
               if (currentAttackerId == null
                  || !(level.getEntity(currentAttackerId) instanceof Mob attacker)
                  || !attacker.isAlive()
                  || attacker.isRemoved()
                  || !var20.danceSessionByFollower.containsKey(currentAttackerId)) {
                  var20.danceAttackerByTarget.put(targetId, followerId);
                  var20.danceTargetByAttacker.put(followerId, targetId);
                  return target;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private static boolean isTargetNearDanceSession(LivingEntity target, DullingLeaderFollowerManager.KaiserDanceSession session, double searchRadius) {
      if (target != null && session != null) {
         double allowed = Math.max(1.0, searchRadius) + session.enclosingRadius;
         return target.position().distanceToSqr(session.center) <= allowed * allowed;
      } else {
         return false;
      }
   }

   private static boolean isDanceTargetTemporarilyInaccessible(ServerLevel level, LivingEntity target) {
      if (level != null && target != null) {
         Long until = stateFor(level).inaccessibleDanceTargetsUntil.get(target.getUUID());
         return until != null && until > level.getGameTime();
      } else {
         return true;
      }
   }

   public static void releaseKaiserDanceTurnTarget(Mob follower, LivingEntity target, boolean markTargetInaccessible) {
      if (follower != null) {
         DullingLeaderFollowerManager.LevelState state = stateFor(follower.level());
         UUID followerId = follower.getUUID();
         UUID targetId = target == null ? state.danceTargetByAttacker.remove(followerId) : target.getUUID();
         if (targetId != null) {
            UUID attackerId = state.danceAttackerByTarget.get(targetId);
            if (followerId.equals(attackerId)) {
               state.danceAttackerByTarget.remove(targetId);
            }

            if (target != null && markTargetInaccessible && follower.level() instanceof ServerLevel level) {
               state.inaccessibleDanceTargetsUntil.put(targetId, level.getGameTime() + 80L);
            }
         }
      }
   }

   public static final class KaiserDanceSession {
      public final UUID sessionId;
      public final Vec3 center;
      public final double enclosingRadius;
      public final int kaiserCount;
      public final List<UUID> kaiserIds;

      private KaiserDanceSession(UUID sessionId, Vec3 center, double enclosingRadius, List<UUID> kaiserIds) {
         this.sessionId = sessionId;
         this.center = center;
         this.enclosingRadius = enclosingRadius;
         this.kaiserIds = Collections.unmodifiableList(new ArrayList<>(kaiserIds));
         this.kaiserCount = this.kaiserIds.size();
      }
   }

   private static class LevelState {
      long lastRefreshTick = Long.MIN_VALUE;
      long lastDanceRefreshTick = Long.MIN_VALUE;
      final Set<UUID> viableLeaders = new HashSet<>();
      final Map<UUID, UUID> leaderByFollower = new HashMap<>();
      final Map<UUID, Set<UUID>> followersByLeader = new HashMap<>();
      final Map<UUID, DullingLeaderFollowerManager.KaiserDanceSession> kaiserDanceSessions = new HashMap<>();
      final Map<UUID, UUID> danceSessionByFollower = new HashMap<>();
      final Map<UUID, Set<UUID>> followersByDanceSession = new HashMap<>();
      final Map<UUID, UUID> danceAttackerByTarget = new HashMap<>();
      final Map<UUID, UUID> danceTargetByAttacker = new HashMap<>();
      final Map<UUID, Long> inaccessibleDanceTargetsUntil = new HashMap<>();
   }
}
