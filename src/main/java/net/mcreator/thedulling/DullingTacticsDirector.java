package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class DullingTacticsDirector {
   private static final TagKey<EntityType<?>> DULL_ALLY = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final String[] TEMPLATE_NAMES = new String[]{
      "SWARM_CONTROL", "BUNKER_BREAK", "CHASE_NET", "EXECUTE_DUEL", "BUFF_PURGE", "HOLD_GROUND", "PROGENITOR_FARM", "ARTILLERY_LINE", "DISRUPT_CHAOS"
   };
   private static final String[] AXIS_NAMES = new String[]{
      "swarm", "progenitor", "sabotage", "support", "anti_air", "artillery", "interceptor", "siege", "tank", "anchor", "assassin", "controller", "commander"
   };
   private static final float AXIS_EMA_ALPHA = 0.45F;
   private static final double AXIS_SUCCESS_THRESHOLD = 0.62;
   private static final double AXIS_FAIL_THRESHOLD = 0.38;
   private static final double AXIS_BIAS_CAP = 1.25;
   private static final int AXIS_MEMORY_TTL_TICKS = 36000;
   private static final int EVAL_DELAY_TICKS = 240;
   private static final int BATTLE_RADIUS = 24;
   private static final int BATTLE_Y = 24;
   private static final int BATTLE_MAX_AGE_TICKS = 1200;
   private static final int PROFILE_TTL_TICKS = 24000;
   private static final int DIRECTOR_PERIOD_TICKS = 40;
   private static final double UCB_C = 0.85;
   private static final double BONUS_MEAN_W = 0.22;
   private static final double BONUS_EXP_W = 0.16;
   private static final double BONUS_CAP = 0.42;
   private static final double BLEND_ALPHA = 0.35;
   private static final float EMA_ALPHA = 0.18F;
   private static final int TARGET_FIND_RADIUS = 128;
   private static final int TARGET_FIND_Y = 96;
   private static final int MAX_EVAL_ROUNDS = 2;
   private static int directorTimer = 0;
   private static final Map<UUID, DullingTacticsDirector.BattleRecord> battlesByTarget = new HashMap<>();
   private static final Map<UUID, DullingTacticsDirector.PlayerProfile> profiles = new HashMap<>();
   private static final Map<Integer, DullingTacticsDirector.BanditTable> banditByScenario = new HashMap<>();
   private static final Map<String, DullingTacticsDirector.AxisMemoryTable> axisMemoryByProfile = new HashMap<>();

   private DullingTacticsDirector() {
   }

   public static int computeScenarioKey(
      boolean playerTarget, int tier, double highThreat, double swarm, double entrench, double escape, double buffs, double dps, double enclosed
   ) {
      int bThreat = bin3(highThreat, 0.45, 1.05);
      int bSwarm = bin3(swarm, 0.35, 0.9);
      int bEntrench = bin3(entrench, 0.45, 1.0);
      int bEscape = bin3(escape, 0.45, 1.0);
      int bBuffs = bin3(buffs, 0.25, 0.7);
      int bDps = bin3(dps, 0.35, 1.0);
      int bEncl = bin3(enclosed, 0.2, 0.65);
      int tierBand = tier >= 4 ? 2 : (tier >= 2 ? 1 : 0);
      int key = 0;
      key |= playerTarget ? 1 : 0;
      key |= (tierBand & 3) << 1;
      key |= (bThreat & 3) << 3;
      key |= (bSwarm & 3) << 5;
      key |= (bEntrench & 3) << 7;
      key |= (bEscape & 3) << 9;
      key |= (bBuffs & 3) << 11;
      key |= (bDps & 3) << 13;
      return key | (bEncl & 3) << 15;
   }

   public static double getUcbBonus(int scenarioKey, String templateName) {
      int idx = templateIndex(templateName);
      if (idx < 0) {
         return 0.0;
      } else {
         DullingTacticsDirector.BanditTable table = banditByScenario.computeIfAbsent(scenarioKey, k -> new DullingTacticsDirector.BanditTable());
         int trials = table.trials[idx];
         double mean = trials > 0 ? table.rewardSum[idx] / (double)trials : 0.0;
         int total = table.totalTrials();
         double explore = 0.85 * Math.sqrt(Math.log((double)total + 1.0) / ((double)trials + 1.0));
         double bonus = mean * 0.22 + explore * 0.16;
         if (trials == 0) {
            bonus = Math.max(bonus, 0.18);
         }

         return Mth.clamp(bonus, 0.0, 0.42);
      }
   }

   public static String computeTargetProfileKey(
      EntityType<?> targetType,
      boolean playerTarget,
      int tier,
      double combatPoints,
      boolean airborne,
      boolean healerLike,
      boolean entrenched,
      boolean escapey,
      boolean buffed,
      boolean swarmy
   ) {
      ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(targetType);
      String typeKey = playerTarget ? "player" : (id != null ? id.toString() : "unknown");
      int tierBand = tier >= 4 ? 2 : (tier >= 2 ? 1 : 0);
      int powerBand = combatPoints >= 80.0 ? 2 : (combatPoints >= 28.0 ? 1 : 0);
      return typeKey
         + "|tb"
         + tierBand
         + "|pb"
         + powerBand
         + "|air"
         + (airborne ? 1 : 0)
         + "|heal"
         + (healerLike ? 1 : 0)
         + "|ent"
         + (entrenched ? 1 : 0)
         + "|esc"
         + (escapey ? 1 : 0)
         + "|buf"
         + (buffed ? 1 : 0)
         + "|swm"
         + (swarmy ? 1 : 0);
   }

   public static double getAxisBias(String targetProfileKey, String axisName) {
      if (targetProfileKey != null && axisName != null) {
         int idx = axisIndex(axisName);
         if (idx < 0) {
            return 0.0;
         } else {
            DullingTacticsDirector.AxisMemoryTable table = axisMemoryByProfile.get(targetProfileKey);
            if (table != null && table.trials[idx] > 0) {
               double mean = (double)table.emaReward[idx];
               double streakAdj = (double)table.successStreak[idx] * 0.06 - (double)table.failStreak[idx] * 0.1;
               double confidence = Math.min(1.0, 0.45 + (double)table.trials[idx] * 0.28);
               double bias = ((mean - 0.5) * 2.4 + streakAdj) * confidence;
               return Mth.clamp(bias, -1.25, 1.25);
            } else {
               return 0.0;
            }
         }
      } else {
         return 0.0;
      }
   }

   private static boolean isDirectorCombatPlayer(Player p) {
      return p != null && p.isAlive() && !p.isSpectator() && !p.isCreative();
   }

   public static void observePlayerTarget(
      ServerLevel level,
      Player player,
      long nowTick,
      double threat,
      float buffReliance,
      double escapeScore,
      double entrenchScore,
      float coverScore,
      float enclosureScore
   ) {
      UUID id = player.getUUID();
      DullingTacticsDirector.PlayerProfile p = profiles.computeIfAbsent(id, k -> new DullingTacticsDirector.PlayerProfile());
      p.lastSeenTick = nowTick;
      p.avgThreat = ema(p.avgThreat, (float)threat, 0.18F);
      p.avgBuffRel = ema(p.avgBuffRel, buffReliance, 0.18F);
      p.avgEscape = ema(p.avgEscape, (float)escapeScore, 0.18F);
      p.avgEntrench = ema(p.avgEntrench, (float)entrenchScore, 0.18F);
      p.avgCover = ema(p.avgCover, coverScore, 0.18F);
      p.avgEnclosure = ema(p.avgEnclosure, enclosureScore, 0.18F);
      p.samples++;
   }

   public static double blendEscape(UUID playerId, double currentEscape) {
      DullingTacticsDirector.PlayerProfile p = profiles.get(playerId);
      return p != null && p.samples >= 4 ? currentEscape * 0.65 + (double)p.avgEscape * 0.35 : currentEscape;
   }

   public static double blendEntrench(UUID playerId, double currentEntrench) {
      DullingTacticsDirector.PlayerProfile p = profiles.get(playerId);
      return p != null && p.samples >= 4 ? currentEntrench * 0.65 + (double)p.avgEntrench * 0.35 : currentEntrench;
   }

   public static double blendBuffReliance(UUID playerId, double currentBuffs) {
      DullingTacticsDirector.PlayerProfile p = profiles.get(playerId);
      return p != null && p.samples >= 4 ? currentBuffs * 0.65 + (double)p.avgBuffRel * 0.35 : currentBuffs;
   }

   public static void onBattleScheduled(
      ServerLevel level,
      ResourceLocation dimId,
      long chunkLong,
      UUID targetId,
      String templateName,
      int scenarioKey,
      long nowTick,
      BlockPos origin,
      float targetHp,
      double targetMaxHp
   ) {
      onBattleScheduled(level, dimId, chunkLong, targetId, templateName, scenarioKey, nowTick, origin, targetHp, targetMaxHp, null, null);
   }

   public static void onBattleScheduled(
      ServerLevel level,
      ResourceLocation dimId,
      long chunkLong,
      UUID targetId,
      String templateName,
      int scenarioKey,
      long nowTick,
      BlockPos origin,
      float targetHp,
      double targetMaxHp,
      String targetProfileKey,
      Map<String, Integer> usedAxes
   ) {
      DullingTacticsDirector.BattleCounts base = scanBattleArea(level, origin);
      DullingTacticsDirector.BattleRecord br = new DullingTacticsDirector.BattleRecord();
      br.dimId = dimId;
      br.chunkLong = chunkLong;
      br.targetId = targetId;
      br.templateName = templateName;
      br.scenarioKey = scenarioKey;
      br.targetProfileKey = targetProfileKey;
      br.startTick = nowTick;
      br.evalTick = nowTick + 240L;
      br.origin = origin.immutable();
      br.baseEnemyCount = base.enemyCount;
      br.baseDullCount = base.dullCount;
      br.baseDullAxisCounts.putAll(base.dullAxisCounts);
      br.baseHp = targetHp;
      br.baseMaxHp = (float)Math.max(1.0, targetMaxHp);
      br.minHp = targetHp;
      br.lastTargetPos = br.origin;
      br.rounds = 0;
      br.spawnCost = 0;
      if (usedAxes != null && !usedAxes.isEmpty()) {
         br.usedAxes.putAll(usedAxes);
      }

      battlesByTarget.put(targetId, br);
   }

   public static void cleanup(long nowTick) {
      Iterator<Entry<UUID, DullingTacticsDirector.PlayerProfile>> itP = profiles.entrySet().iterator();

      while (itP.hasNext()) {
         DullingTacticsDirector.PlayerProfile p = itP.next().getValue();
         if (p.lastSeenTick > 0L && p.lastSeenTick < nowTick - 24000L) {
            itP.remove();
         }
      }

      Iterator<Entry<UUID, DullingTacticsDirector.BattleRecord>> itB = battlesByTarget.entrySet().iterator();

      while (itB.hasNext()) {
         DullingTacticsDirector.BattleRecord b = itB.next().getValue();
         if (b.startTick < nowTick - 1200L) {
            itB.remove();
         }
      }

      Iterator<Entry<String, DullingTacticsDirector.AxisMemoryTable>> itA = axisMemoryByProfile.entrySet().iterator();

      while (itA.hasNext()) {
         DullingTacticsDirector.AxisMemoryTable a = itA.next().getValue();
         if (a.lastTouchedTick > 0L && a.lastTouchedTick < nowTick - 36000L) {
            itA.remove();
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent e) {
      if (e.phase == Phase.END) {
         if (++directorTimer >= 40) {
            directorTimer = 0;
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
               long nowTick = (long)server.getTickCount();
               if (battlesByTarget.isEmpty()) {
                  if (nowTick % 600L == 0L) {
                     cleanup(nowTick);
                  }
               } else {
                  List<UUID> toRemove = new ArrayList<>();

                  for (DullingTacticsDirector.BattleRecord b : battlesByTarget.values()) {
                     ServerLevel level = findLevel(server, b.dimId);
                     if (level == null) {
                        toRemove.add(b.targetId);
                     } else {
                        LivingEntity target = findTargetNear(level, b.origin, b.targetId);
                        if (target != null && target.isAlive()) {
                           BlockPos tp = target.blockPosition();
                           if (tp.distSqr(b.origin) > 64.0) {
                              b.origin = tp.immutable();
                           }

                           b.lastTargetPos = tp.immutable();
                           b.minHp = Math.min(b.minHp, target.getHealth());
                        }

                        if (nowTick >= b.evalTick) {
                           DullingTacticsDirector.BattleCounts after = scanBattleArea(level, b.origin);
                           double reward = scoreBattle(b, after, target);
                           applyReward(b.scenarioKey, b.templateName, reward);
                           applyAxisOutcome(b, after, reward, nowTick);
                           if (target != null && target.isAlive() && b.rounds < 2) {
                              b.rounds++;
                              b.startTick = nowTick;
                              b.evalTick = nowTick + 240L;
                              b.baseEnemyCount = after.enemyCount;
                              b.baseDullCount = after.dullCount;
                              b.baseHp = target.getHealth();
                              b.baseMaxHp = (float)Math.max(1.0, target.getAttributeValue(Attributes.MAX_HEALTH));
                              b.minHp = b.baseHp;
                           } else {
                              toRemove.add(b.targetId);
                           }
                        }
                     }
                  }

                  for (UUID id : toRemove) {
                     battlesByTarget.remove(id);
                  }

                  if (nowTick % 600L == 0L) {
                     cleanup(nowTick);
                  }
               }
            }
         }
      }
   }

   private static double scoreBattle(DullingTacticsDirector.BattleRecord b, DullingTacticsDirector.BattleCounts after, LivingEntity target) {
      if (target != null && !target.isAlive()) {
         return 1.0;
      } else {
         boolean targetMissing = target == null;
         double hpFrac = 0.0;
         if (!targetMissing && target != null) {
            hpFrac = Mth.clamp((double)(b.baseHp - b.minHp) / Math.max(1.0, (double)b.baseHp), 0.0, 1.0);
         }

         double enemyFrac = 0.0;
         if (b.baseEnemyCount > 0) {
            enemyFrac = (double)(b.baseEnemyCount - after.enemyCount) / (double)Math.max(1, b.baseEnemyCount);
            enemyFrac = Mth.clamp(enemyFrac, -1.0, 1.0);
         }

         double dullLoss = 0.0;
         if (b.baseDullCount > 0) {
            int diff = b.baseDullCount - after.dullCount;
            if (diff > 0) {
               dullLoss = (double)diff / (double)Math.max(1, b.baseDullCount);
               dullLoss = Mth.clamp(dullLoss, 0.0, 1.0);
            }
         }

         if (targetMissing && after.enemyCount <= Math.max(0, b.baseEnemyCount - 2)) {
            return 0.78;
         } else {
            double reward = 0.0;
            reward += hpFrac * 0.62;
            reward += enemyFrac * 0.18;
            reward -= dullLoss * 0.35;
            if (targetMissing) {
               reward *= 0.65;
            }

            return Mth.clamp(reward, 0.0, 1.0);
         }
      }
   }

   private static void applyReward(int scenarioKey, String templateName, double reward) {
      int idx = templateIndex(templateName);
      if (idx >= 0) {
         DullingTacticsDirector.BanditTable t = banditByScenario.computeIfAbsent(scenarioKey, k -> new DullingTacticsDirector.BanditTable());
         t.trials[idx]++;
         t.rewardSum[idx] = t.rewardSum[idx] + reward;
      }
   }

   private static DullingTacticsDirector.BattleCounts scanBattleArea(ServerLevel level, BlockPos origin) {
      DullingTacticsDirector.BattleCounts out = new DullingTacticsDirector.BattleCounts();
      AABB box = new AABB(origin).inflate(24.0, 24.0, 24.0);

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ex -> ex != null && ex.isAlive())) {
         if (!(e instanceof Player p) || isDirectorCombatPlayer(p)) {
            if (e.getType().is(DULL_ALLY)) {
               out.dullCount++;
               collectAxesForType(e.getType(), out.dullAxisCounts);
            } else {
               out.enemyCount++;
            }
         }
      }

      return out;
   }

   private static LivingEntity findTargetNear(ServerLevel level, BlockPos origin, UUID id) {
      AABB box = new AABB(origin).inflate(128.0, 96.0, 128.0);

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, ex -> ex != null && ex.isAlive())) {
         if (id.equals(e.getUUID())) {
            return e;
         }
      }

      for (Player p : level.players()) {
         if (id.equals(p.getUUID()) && p.blockPosition().distSqr(origin) <= 16384.0) {
            return p;
         }
      }

      return null;
   }

   private static ServerLevel findLevel(MinecraftServer server, ResourceLocation dimId) {
      for (ServerLevel lvl : server.getAllLevels()) {
         if (lvl.dimension().location().equals(dimId)) {
            return lvl;
         }
      }

      return null;
   }

   private static void applyAxisOutcome(DullingTacticsDirector.BattleRecord b, DullingTacticsDirector.BattleCounts after, double reward, long nowTick) {
      if (b.targetProfileKey != null && !b.usedAxes.isEmpty()) {
         DullingTacticsDirector.AxisMemoryTable table = axisMemoryByProfile.computeIfAbsent(
            b.targetProfileKey, k -> new DullingTacticsDirector.AxisMemoryTable()
         );
         table.lastTouchedTick = nowTick;

         for (Entry<String, Integer> en : b.usedAxes.entrySet()) {
            String axis = en.getKey();
            int idx = axisIndex(axis);
            if (idx >= 0) {
               int usedCount = Math.max(1, en.getValue());
               int baseCount = b.baseDullAxisCounts.getOrDefault(axis, 0);
               int afterCount = after.dullAxisCounts.getOrDefault(axis, 0);
               int expectedCount = Math.max(usedCount, baseCount);
               double localLossFrac = expectedCount > 0 ? (double)Math.max(0, expectedCount - afterCount) / (double)expectedCount : 0.0;
               localLossFrac = Mth.clamp(localLossFrac, 0.0, 1.0);
               double sampleReward = reward - localLossFrac * (0.2 + (1.0 - reward) * 0.45);
               if (reward >= 0.7 && localLossFrac <= 0.15) {
                  sampleReward += 0.08;
               }

               if (reward <= 0.35 && localLossFrac >= 0.5) {
                  sampleReward -= 0.12;
               }

               sampleReward = Mth.clamp(sampleReward, 0.0, 1.0);
               updateAxisMemory(table, idx, sampleReward);
            }
         }
      }
   }

   private static void updateAxisMemory(DullingTacticsDirector.AxisMemoryTable table, int idx, double reward) {
      table.trials[idx]++;
      if (table.trials[idx] <= 1) {
         table.emaReward[idx] = (float)reward;
      } else {
         table.emaReward[idx] = table.emaReward[idx] + (float)((reward - (double)table.emaReward[idx]) * 0.45F);
      }

      if (reward >= 0.62) {
         table.successStreak[idx]++;
         table.failStreak[idx] = 0;
      } else if (reward <= 0.38) {
         table.failStreak[idx]++;
         table.successStreak[idx] = 0;
      } else {
         table.successStreak[idx] = Math.max(0, table.successStreak[idx] - 1);
         table.failStreak[idx] = Math.max(0, table.failStreak[idx] - 1);
      }
   }

   private static int axisIndex(String name) {
      if (name == null) {
         return -1;
      } else {
         for (int i = 0; i < AXIS_NAMES.length; i++) {
            if (name.equals(AXIS_NAMES[i])) {
               return i;
            }
         }

         return -1;
      }
   }

   private static void incAxis(Map<String, Integer> out, String axis) {
      if (axis != null) {
         out.put(axis, out.getOrDefault(axis, 0) + 1);
      }
   }

   private static void addAxisOnce(List<String> axes, String axis) {
      if (axis != null) {
         if (!axes.contains(axis)) {
            axes.add(axis);
         }
      }
   }

   private static void collectAxesForType(EntityType<?> type, Map<String, Integer> out) {
      if (type != null && out != null) {
         List<String> axes = new ArrayList<>(8);
         String atk = DullingSpawnClassTags.getAttackClass(type);
         String util = DullingSpawnClassTags.getUtilClass(type);
         if ("grunt".equals(atk)) {
            addAxisOnce(axes, "swarm");
         }

         if ("bruiser".equals(atk)) {
            addAxisOnce(axes, "tank");
         }

         if ("tank".equals(atk)) {
            addAxisOnce(axes, "tank");
            addAxisOnce(axes, "anchor");
         }

         if ("artillery".equals(atk)) {
            addAxisOnce(axes, "artillery");
         }

         if ("controller".equals(atk)) {
            addAxisOnce(axes, "controller");
         }

         if ("assassin".equals(atk)) {
            addAxisOnce(axes, "assassin");
         }

         if ("passive".equals(atk)) {
            addAxisOnce(axes, "support");
         }

         if ("fodder".equals(util)) {
            addAxisOnce(axes, "swarm");
         }

         if ("support".equals(util)) {
            addAxisOnce(axes, "support");
         }

         if ("sabotage".equals(util)) {
            addAxisOnce(axes, "sabotage");
         }

         if ("interceptor".equals(util)) {
            addAxisOnce(axes, "interceptor");
         }

         if ("siege".equals(util)) {
            addAxisOnce(axes, "siege");
         }

         if ("anchor".equals(util)) {
            addAxisOnce(axes, "anchor");
         }

         if ("progenitor".equals(util)) {
            addAxisOnce(axes, "progenitor");
         }

         if ("commander".equals(util)) {
            addAxisOnce(axes, "commander");
         }

         if (DullingSpawnCapabilityTags.has(type, "anti_air")) {
            addAxisOnce(axes, "anti_air");
         }

         if (DullingSpawnCapabilityTags.has(type, "healer")) {
            addAxisOnce(axes, "support");
         }

         if (DullingSpawnCapabilityTags.has(type, "cleanser")) {
            addAxisOnce(axes, "support");
         }

         if (DullingSpawnCapabilityTags.has(type, "long_range")) {
            addAxisOnce(axes, "artillery");
         }

         if (DullingSpawnCapabilityTags.has(type, "block_breaking")) {
            addAxisOnce(axes, "siege");
         }

         if (DullingSpawnCapabilityTags.has(type, "anti_heal")) {
            addAxisOnce(axes, "sabotage");
         }

         if (DullingSpawnCapabilityTags.has(type, "flying")) {
            addAxisOnce(axes, "interceptor");
         }

         if (DullingSpawnCapabilityTags.has(type, "stationary")) {
            addAxisOnce(axes, "anchor");
         }

         for (String axis : axes) {
            incAxis(out, axis);
         }
      }
   }

   private static int templateIndex(String name) {
      if (name == null) {
         return -1;
      } else {
         for (int i = 0; i < TEMPLATE_NAMES.length; i++) {
            if (name.equals(TEMPLATE_NAMES[i])) {
               return i;
            }
         }

         return -1;
      }
   }

   private static int bin3(double v, double a, double b) {
      if (v < a) {
         return 0;
      } else {
         return v < b ? 1 : 2;
      }
   }

   private static float ema(float cur, float sample, float alpha) {
      return cur <= 0.0F && sample > 0.0F ? sample : cur + (sample - cur) * alpha;
   }

   private static class AxisMemoryTable {
      long lastTouchedTick = 0L;
      final int[] trials = new int[DullingTacticsDirector.AXIS_NAMES.length];
      final float[] emaReward = new float[DullingTacticsDirector.AXIS_NAMES.length];
      final int[] successStreak = new int[DullingTacticsDirector.AXIS_NAMES.length];
      final int[] failStreak = new int[DullingTacticsDirector.AXIS_NAMES.length];
   }

   private static class BanditTable {
      final int[] trials = new int[DullingTacticsDirector.TEMPLATE_NAMES.length];
      final double[] rewardSum = new double[DullingTacticsDirector.TEMPLATE_NAMES.length];

      int totalTrials() {
         int t = 0;

         for (int v : this.trials) {
            t += v;
         }

         return t;
      }
   }

   private static class BattleCounts {
      int enemyCount = 0;
      int dullCount = 0;
      final Map<String, Integer> dullAxisCounts = new HashMap<>();
   }

   private static class BattleRecord {
      ResourceLocation dimId;
      long chunkLong;
      UUID targetId;
      String templateName;
      int scenarioKey;
      String targetProfileKey;
      long startTick;
      long evalTick;
      BlockPos origin;
      int baseEnemyCount;
      int baseDullCount;
      final Map<String, Integer> baseDullAxisCounts = new HashMap<>();
      final Map<String, Integer> usedAxes = new HashMap<>();
      float baseHp;
      float baseMaxHp;
      float minHp;
      BlockPos lastTargetPos;
      int rounds;
      int spawnCost;
   }

   private static class PlayerProfile {
      long lastSeenTick = 0L;
      int samples = 0;
      float avgThreat = 0.0F;
      float avgBuffRel = 0.0F;
      float avgEscape = 0.0F;
      float avgEntrench = 0.0F;
      float avgCover = 0.0F;
      float avgEnclosure = 0.0F;
   }
}
