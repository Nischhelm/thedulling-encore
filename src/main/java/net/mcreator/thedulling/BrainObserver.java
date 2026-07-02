package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.registries.ForgeRegistries;

public final class BrainObserver {
   private static final String CAN_SEE_BRAIN_KEY = "canseebrain";
   private static final int PLAYER_CHAT_GAP_TICKS = 20;
   private static final int DUPLICATE_SUPPRESS_TICKS = 200;
   private static final Map<UUID, Long> nextAllowedChatTick = new HashMap<>();
   private static final Map<UUID, Map<String, Long>> duplicateSuppressUntil = new HashMap<>();
   private static final String MSG_ENEMY_DREW_BLOOD = "%s must die.";
   private static final String MSG_ENEMY_UNDER_PRESSURE = "%s is being dealt with presently.";
   private static final String MSG_PERSECUTED_MARK = "%s has been persecuted.";
   private static final String MSG_RARE_SCAN_DISCOVERY = "There is movement in our territory near %s.";
   private static final String MSG_PRIORITY_TARGET = "%s has remained in our territory far too long.";
   private static final String MSG_BURST_MOVEMENT = "%s shows agility.";
   private static final String MSG_SLIPPING_AWAY = "%s retreats. Such cowardice is an insult to The Firstborn.";
   private static final String MSG_BREAKING_SIGHTLINES = "%s evades our sight.";
   private static final String MSG_DUG_IN = "%s attempts to hide in terrain. We are the terrain.";
   private static final String MSG_BUFF_RELIANT = "%s leans heavily on external boons. Cowardice.";
   private static final String MSG_HEAVY_DAMAGE = "%s is cutting down our forces quickly. Embody The Firstborn's wrath.";
   private static final String MSG_HARD_TO_BRING_DOWN = "%s is proving difficult to bring down. Embody The Firstborn's tenacity.";
   private static final String MSG_CLUSTERED_WITH_ALLIES = "%s is moving within a cluster; local swarm pressure is high.";
   private static final String MSG_KEEPING_DISTANCE = "%s is distant.";
   private static final String MSG_ALREADY_SWARMED = "%s is already being heavily engaged; further commitment is withheld.";
   private static final String MSG_TARGET_ON_DIM_COOLDOWN = "%s remains on recent memory; neighboring territory will not yet answer again.";
   private static final String MSG_TARGET_UNDERWATER = "%s is submerged, leave the filthy sea dwellers to our abyssal forces.";
   private static final String MSG_DESTROYER_HANDLING = "%s is already within the reach of a Destroyer. No further answer is required.";
   private static final String MSG_RESERVE_REPLENISHED = "The %s situation intensifies. Our reserves are regenerating.";
   private static final String MSG_RESERVE_EXHAUSTED = "The Dullstone surrounding %s hungers. Replenish our reserves.";
   private static final String MSG_COOLDOWN_DELAY = "Reinforcements will be provided in due time for %s.";
   private static final String MSG_BUDGET_DELAY = "Further action will be taken against %s in due time.";
   private static final String MSG_HARD_GAP_DELAY = "We cannot send more reinforcements at this time. Embody The Firstborn's patience.";
   private static final String MSG_TEMPLATE_SWARM_CONTROL = "%s is best answered by swarm pressure and crowd control.";
   private static final String MSG_TEMPLATE_BUNKER_BREAK = "%s is relying too heavily on position. A bunker-breaking answer is forming.";
   private static final String MSG_TEMPLATE_CHASE_NET = "%s is being treated as an escape risk. Interception is being considered.";
   private static final String MSG_TEMPLATE_EXECUTE_DUEL = "%s necessitates a sharper, more focused answer.";
   private static final String MSG_TEMPLATE_BUFF_PURGE = "%s is leaning on enhancements. Sabotage is being prioritized.";
   private static final String MSG_TEMPLATE_HOLD_GROUND = "%s is best met with a steadier line and sustained pressure.";
   private static final String MSG_TEMPLATE_PROGENITOR_FARM = "Bountiful prey surrounds %s, begin harvesting.";
   private static final String MSG_TEMPLATE_ARTILLERY_LINE = "%s is favoring cover and distance. Artillery pressure is appropriate.";
   private static final String MSG_TEMPLATE_DISRUPT_CHAOS = "The field around %s is unstable. The Firstborn must control all.";
   private static final String MSG_COMMANDER_DESIRED = "The situation surrounding %s has attracted the attention of our ascended brethren. Bow for their arrival.";
   private static final String MSG_COMMANDER_HELD_BACK = "More of our ascended brethren are not needed to deal with %s. Embody the Firstborn's temperance.";
   private static final String MSG_PLAN_ATTACK_CLASS = "Planned answer near %s includes %dx %s bodies.";
   private static final String MSG_PLAN_UTIL_CLASS = "Planned answer near %s includes %dx %s specialists.";
   private static final String MSG_PLAN_MIXED_CLASS = "Planned answer near %s includes %dx %s-%s bodies.";
   private static final String MSG_WAVE_BUDGET = "A response near %s is being sized at roughly %.0f points, with a hard ceiling near %.0f.";
   private static final String MSG_WAVE_SELECTED = "Resolved answer for %s: %s (%.0f points).";
   private static final String MSG_WAVE_EMPTY = "No viable answer could be formed for %s under current constraints.";
   private static final String MSG_WAVE_NOT_NEEDED = "%s does not sate our hunger.";
   private static final String MSG_BATTLE_SCHEDULED = "An answer has been committed against %s. Embody The Firstborn's strength.";
   private static final String MSG_COOLDOWN_SET = "Follow-up pressure against %s will pause for %d ticks.";
   private static final String MSG_CHUNK_WENT_QUIET = "The territory at %s has gone quiet for now.";
   private static final String MSG_CHUNK_LOST = "The territory at %s is no longer ours.";

   private BrainObserver() {
   }

   public static boolean canSeeBrain(Player player) {
      return player != null && player.getPersistentData().getBoolean("canseebrain");
   }

   public static void setCanSeeBrain(Player player, boolean value) {
      if (player != null) {
         player.getPersistentData().putBoolean("canseebrain", value);
      }
   }

   private static void emit(ServerLevel level, String dedupeKey, String text) {
      if (level != null && dedupeKey != null && text != null && !text.isEmpty()) {
         long nowTick = (long)level.getServer().getTickCount();

         for (Player player : level.players()) {
            if (canSeeBrain(player)) {
               long allowedAt = nextAllowedChatTick.getOrDefault(player.getUUID(), 0L);
               if (nowTick >= allowedAt) {
                  Map<String, Long> recent = duplicateSuppressUntil.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
                  long suppressUntil = recent.getOrDefault(dedupeKey, 0L);
                  if (nowTick >= suppressUntil) {
                     player.displayClientMessage(Component.literal(text).withStyle(ChatFormatting.GRAY), false);
                     nextAllowedChatTick.put(player.getUUID(), nowTick + 20L);
                     recent.put(dedupeKey, nowTick + 200L);
                  }
               }
            }
         }
      }
   }

   private static String key(String base, LivingEntity e) {
      return base + ":" + (e == null ? "null" : e.getUUID().toString());
   }

   private static String key(String base, String extra) {
      return base + ":" + extra;
   }

   private static String key(String base, ChunkPos cp) {
      return base + ":" + cp.x + ":" + cp.z;
   }

   private static String nameOf(LivingEntity e) {
      if (e == null) {
         return "something";
      } else {
         String s = e.getDisplayName().getString();
         return s != null && !s.isBlank() ? s : "something";
      }
   }

   private static String chunkName(ChunkPos cp) {
      return cp == null ? "[unknown chunk]" : "[" + cp.x + ", " + cp.z + "]";
   }

   private static String pretty(String raw) {
      if (raw != null && !raw.isBlank()) {
         String[] parts = raw.toLowerCase().split("_");
         StringBuilder out = new StringBuilder();

         for (int i = 0; i < parts.length; i++) {
            if (!parts[i].isEmpty()) {
               if (out.length() > 0) {
                  out.append(' ');
               }

               out.append(Character.toUpperCase(parts[i].charAt(0)));
               if (parts[i].length() > 1) {
                  out.append(parts[i].substring(1));
               }
            }
         }

         return out.toString();
      } else {
         return "unknown";
      }
   }

   private static String entityTypeName(EntityType<?> type) {
      if (type == null) {
         return "unknown unit";
      } else {
         ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(type);
         return id == null ? "unknown unit" : pretty(id.getPath());
      }
   }

   private static String summarizeWave(List<EntityType<? extends Mob>> types) {
      if (types != null && !types.isEmpty()) {
         Map<String, Integer> counts = new LinkedHashMap<>();

         for (EntityType<? extends Mob> t : types) {
            String n = entityTypeName(t);
            counts.put(n, counts.getOrDefault(n, 0) + 1);
         }

         List<Entry<String, Integer>> entries = new ArrayList<>(counts.entrySet());
         entries.sort(Comparator.comparingInt(Entry::getValue).reversed().thenComparing(Entry::getKey));
         StringBuilder out = new StringBuilder();
         int shown = 0;

         for (Entry<String, Integer> e : entries) {
            if (shown >= 4) {
               break;
            }

            if (out.length() > 0) {
               out.append(", ");
            }

            out.append(e.getValue()).append("x ").append(e.getKey());
            shown++;
         }

         if (entries.size() > shown) {
            out.append(", ...");
         }

         return out.toString();
      } else {
         return "nothing";
      }
   }

   public static void noteDamageObservation(ServerLevel level, LivingEntity entity, float amount, boolean attacker) {
      if (level != null && entity != null && !(amount < 6.0F)) {
         if (attacker) {
            emit(level, key("enemy_drew_blood", entity), String.format("%s must die.", nameOf(entity)));
         } else {
            emit(level, key("enemy_under_pressure", entity), String.format("%s is being dealt with presently.", nameOf(entity)));
         }
      }
   }

   public static void notePersecutedMark(ServerLevel level, LivingEntity entity) {
      if (level != null && entity != null) {
         emit(level, key("persecuted", entity), String.format("%s has been persecuted.", nameOf(entity)));
      }
   }

   public static void noteRareScan(ServerLevel level, LivingEntity entity) {
      if (level != null && entity != null) {
         emit(level, key("rare_scan", entity), String.format("There is movement in our territory near %s.", nameOf(entity)));
      }
   }

   public static void noteReserveShift(ServerLevel level, ChunkPos cp, int oldReserve, int newReserve) {
      if (level != null && cp != null && oldReserve != newReserve) {
         if (newReserve > oldReserve) {
            emit(level, key("reserve_up", cp), String.format("The %s situation intensifies. Our reserves are regenerating.", chunkName(cp)));
         } else if (newReserve <= 0) {
            emit(level, key("reserve_empty", cp), String.format("The Dullstone surrounding %s hungers. Replenish our reserves.", chunkName(cp)));
         }
      }
   }

   public static void noteBudgetGate(ServerLevel level, ChunkPos cp) {
      if (level != null && cp != null) {
         emit(level, key("budget_gate", cp), String.format("Further action will be taken against %s in due time.", chunkName(cp)));
      }
   }

   public static void noteHardGap(ServerLevel level, ResourceLocation dimId) {
      if (level != null && dimId != null) {
         emit(level, key("hard_gap", dimId.toString()), "We cannot send more reinforcements at this time. Embody The Firstborn's patience.");
      }
   }

   public static void noteCooldownGate(ServerLevel level, ChunkPos cp) {
      if (level != null && cp != null) {
         emit(level, key("cooldown_gate", cp), String.format("Reinforcements will be provided in due time for %s.", chunkName(cp)));
      }
   }

   public static void noteTargetChosen(ServerLevel level, LivingEntity target) {
      if (level != null && target != null) {
         emit(level, key("priority_target", target), String.format("%s has remained in our territory far too long.", nameOf(target)));
      }
   }

   public static void noteTargetAlreadySwarmed(ServerLevel level, Player target, int aggro) {
      if (level != null && target != null && aggro >= 3) {
         emit(level, key("already_swarmed", target), String.format("%s is already being heavily engaged; further commitment is withheld.", nameOf(target)));
      }
   }

   public static void noteTargetOnDimCooldown(ServerLevel level, LivingEntity target) {
      if (level != null && target != null) {
         emit(
            level, key("dim_cooldown", target), String.format("%s remains on recent memory; neighboring territory will not yet answer again.", nameOf(target))
         );
      }
   }

   public static void noteUnderwaterSkip(ServerLevel level, LivingEntity target) {
      if (level != null && target != null) {
         emit(level, key("underwater_skip", target), String.format("%s is submerged, leave the filthy sea dwellers to our abyssal forces.", nameOf(target)));
      }
   }

   public static void noteDestroyerDominance(ServerLevel level, LivingEntity target) {
      if (level != null && target != null) {
         emit(
            level,
            key("destroyer_handling", target),
            String.format("%s is already within the reach of a Destroyer. No further answer is required.", nameOf(target))
         );
      }
   }

   public static void noteTargetAnalysis(
      ServerLevel level,
      LivingEntity target,
      double threat,
      double combatPoints,
      double swarmLocalScore,
      double displacement5s,
      double escapeScore,
      double entrenchScore,
      float buffRelianceScore,
      double dpsScore,
      double tankScore,
      float coverScore,
      float terrainBlockScore,
      double nearestDullDist,
      boolean hasLOSNearestDull
   ) {
      if (level != null && target != null) {
         if (displacement5s >= 9.0 || escapeScore >= 1.0) {
            emit(level, key("burst_movement", target), String.format("%s shows agility.", nameOf(target)));
         }

         if (escapeScore >= 1.05) {
            emit(level, key("slipping_away", target), String.format("%s retreats. Such cowardice is an insult to The Firstborn.", nameOf(target)));
         }

         if (coverScore >= 0.6F || !hasLOSNearestDull) {
            emit(level, key("breaking_los", target), String.format("%s evades our sight.", nameOf(target)));
         }

         if (entrenchScore >= 0.95 || terrainBlockScore >= 0.66F) {
            emit(level, key("dug_in", target), String.format("%s attempts to hide in terrain. We are the terrain.", nameOf(target)));
         }

         if (buffRelianceScore >= 0.7F) {
            emit(level, key("buff_reliant", target), String.format("%s leans heavily on external boons. Cowardice.", nameOf(target)));
         }

         if (dpsScore >= 1.0 || threat >= 700.0) {
            emit(level, key("heavy_damage", target), String.format("%s is cutting down our forces quickly. Embody The Firstborn's wrath.", nameOf(target)));
         }

         if (tankScore >= 1.1 || combatPoints >= 65.0) {
            emit(
               level,
               key("hard_to_bring_down", target),
               String.format("%s is proving difficult to bring down. Embody The Firstborn's tenacity.", nameOf(target))
            );
         }

         if (swarmLocalScore >= 0.9) {
            emit(level, key("clustered_allies", target), String.format("%s is moving within a cluster; local swarm pressure is high.", nameOf(target)));
         }

         if (nearestDullDist >= 16.0) {
            emit(level, key("keeping_distance", target), String.format("%s is distant.", nameOf(target)));
         }
      }
   }

   public static void noteTemplateChoice(ServerLevel level, LivingEntity target, String templateName) {
      if (level != null && target != null && templateName != null) {
         String msg = switch (templateName) {
            case "SWARM_CONTROL" -> String.format("%s is best answered by swarm pressure and crowd control.", nameOf(target));
            case "BUNKER_BREAK" -> String.format("%s is relying too heavily on position. A bunker-breaking answer is forming.", nameOf(target));
            case "CHASE_NET" -> String.format("%s is being treated as an escape risk. Interception is being considered.", nameOf(target));
            case "EXECUTE_DUEL" -> String.format("%s necessitates a sharper, more focused answer.", nameOf(target));
            case "BUFF_PURGE" -> String.format("%s is leaning on enhancements. Sabotage is being prioritized.", nameOf(target));
            case "HOLD_GROUND" -> String.format("%s is best met with a steadier line and sustained pressure.", nameOf(target));
            case "PROGENITOR_FARM" -> String.format("Bountiful prey surrounds %s, begin harvesting.", nameOf(target));
            case "ARTILLERY_LINE" -> String.format("%s is favoring cover and distance. Artillery pressure is appropriate.", nameOf(target));
            case "DISRUPT_CHAOS" -> String.format("The field around %s is unstable. The Firstborn must control all.", nameOf(target));
            default -> null;
         };
         if (msg != null) {
            emit(level, key("template_" + templateName, target), msg);
         }
      }
   }

   public static void noteCommanderIntent(ServerLevel level, LivingEntity target) {
      if (level != null && target != null) {
         emit(
            level,
            key("commander_desired", target),
            String.format("The situation surrounding %s has attracted the attention of our ascended brethren. Bow for their arrival.", nameOf(target))
         );
      }
   }

   public static void noteCommanderHeldBack(ServerLevel level, LivingEntity target) {
      if (level != null && target != null) {
         emit(
            level,
            key("commander_held_back", target),
            String.format("More of our ascended brethren are not needed to deal with %s. Embody the Firstborn's temperance.", nameOf(target))
         );
      }
   }

   public static void noteWaveBudget(ServerLevel level, LivingEntity target, double desiredPoints, double hardCapPoints) {
      if (level != null && target != null) {
         emit(
            level,
            key("wave_budget", target),
            String.format(
               "A response near %s is being sized at roughly %.0f points, with a hard ceiling near %.0f.", nameOf(target), desiredPoints, hardCapPoints
            )
         );
      }
   }

   public static void notePlannedClass(ServerLevel level, LivingEntity target, String attackClass, String utilClass, int count) {
      if (level != null && target != null && count > 0) {
         String t = nameOf(target);
         String dedupe = "plan_" + attackClass + "_" + utilClass + "_" + count;
         String msg;
         if (attackClass != null && utilClass != null) {
            msg = String.format("Planned answer near %s includes %dx %s-%s bodies.", t, count, pretty(attackClass), pretty(utilClass));
         } else if (attackClass != null) {
            msg = String.format("Planned answer near %s includes %dx %s bodies.", t, count, pretty(attackClass));
         } else {
            if (utilClass == null) {
               return;
            }

            msg = String.format("Planned answer near %s includes %dx %s specialists.", t, count, pretty(utilClass));
         }

         emit(level, key(dedupe, target), msg);
      }
   }

   public static void noteResolvedWave(ServerLevel level, LivingEntity target, List<EntityType<? extends Mob>> toSpawn, double plannedWavePoints) {
      if (level != null && target != null && toSpawn != null && !toSpawn.isEmpty()) {
         emit(
            level,
            key("wave_selected", target),
            String.format("Resolved answer for %s: %s (%.0f points).", nameOf(target), summarizeWave(toSpawn), plannedWavePoints)
         );
      }
   }

   public static void noteWaveEmpty(ServerLevel level, LivingEntity target) {
      if (level != null && target != null) {
         emit(level, key("wave_empty", target), String.format("No viable answer could be formed for %s under current constraints.", nameOf(target)));
      }
   }

   public static void noteWaveNotNeeded(ServerLevel level, LivingEntity target) {
      if (level != null && target != null) {
         emit(level, key("wave_not_needed", target), String.format("%s does not sate our hunger.", nameOf(target)));
      }
   }

   public static void noteBattleScheduled(ServerLevel level, LivingEntity target) {
      if (level != null && target != null) {
         emit(
            level, key("battle_scheduled", target), String.format("An answer has been committed against %s. Embody The Firstborn's strength.", nameOf(target))
         );
      }
   }

   public static void noteCooldownSet(ServerLevel level, LivingEntity target, int cooldownTicks) {
      if (level != null && target != null) {
         emit(level, key("cooldown_set", target), String.format("Follow-up pressure against %s will pause for %d ticks.", nameOf(target), cooldownTicks));
      }
   }

   public static void noteChunkQuiet(ServerLevel level, ChunkPos cp) {
      if (level != null && cp != null) {
         emit(level, key("chunk_quiet", cp), String.format("The territory at %s has gone quiet for now.", chunkName(cp)));
      }
   }

   public static void noteChunkLost(ServerLevel level, ChunkPos cp) {
      if (level != null && cp != null) {
         emit(level, key("chunk_lost", cp), String.format("The territory at %s is no longer ours.", chunkName(cp)));
      }
   }
}
