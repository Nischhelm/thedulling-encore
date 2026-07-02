package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.world.DullingEvolutionManager;
import net.mcreator.thedulling.world.DullingPointsData;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

public final class DullingInfoMessageBuilder {
   private static final int COLOR_HEADER = 11171839;
   private static final int COLOR_TEXT = 14211288;
   private static final int COLOR_MUTED = 9079434;
   private static final int COLOR_CHUNKS = 7651580;
   private static final int COLOR_POINTS = 16765514;
   private static final int COLOR_UNLOCKED = 5635925;
   private static final int COLOR_LOCKED = 16724787;
   private static final int COLOR_FULLY_OCCUPIED = 11579568;

   private DullingInfoMessageBuilder() {
   }

   public static List<Component> buildMessages(MinecraftServer server) {
      List<Component> messages = new ArrayList<>();
      if (server == null) {
         messages.add(colored("Server not available; cannot query Dulling state.", 16724787));
         return messages;
      } else {
         ServerLevel overworld = server.getLevel(Level.OVERWORLD);
         if (overworld == null) {
            messages.add(colored("Overworld not loaded; cannot query Dulling state.", 16724787));
            return messages;
         } else {
            DullingWorldData worldData = DullingWorldData.get(overworld);
            messages.add(colored("=== Dulling Status By Dimension ===", 11171839));

            for (ServerLevel level : server.getAllLevels()) {
               ResourceLocation dimId = level.dimension().location();
               if (!isHiddenDimension(dimId)) {
                  String prettyName = prettifyDimensionName(dimId);
                  int dimColor = dimensionColor(dimId);
                  if (isExcludedDimension(dimId)) {
                     MutableComponent line = Component.literal("");
                     line.append(colored(prettyName, dimColor));
                     line.append(colored(": Fully occupied.", 11579568));
                     messages.add(line);
                  } else {
                     int totalChunks = worldData.getTotalDullingChunks(level);
                     int currentTier = worldData.getInfectionTier(level);
                     int tierCap = worldData.getInfectionTierCap(level);
                     int points = DullingPointsData.get(level).getPoints(level);
                     MutableComponent line = Component.literal("");
                     line.append(colored(prettyName, dimColor));
                     line.append(colored(": ", 14211288));
                     line.append(colored(String.valueOf(totalChunks), 7651580));
                     line.append(colored(" chunks", 14211288));
                     line.append(colored(" | Tier ", 9079434));
                     line.append(colored(String.valueOf(currentTier), tierColor(currentTier)));
                     line.append(colored("/", 9079434));
                     line.append(colored(String.valueOf(tierCap), tierColor(tierCap)));
                     line.append(colored(" | Points: ", 9079434));
                     line.append(colored(String.valueOf(points), 16765514));
                     if (InfectionStateData.usesInfectionState(level)) {
                        line.append(colored(" | Infection Active: ", 9079434));
                        line.append(yesNo(InfectionStateData.isInfectionActive(level)));
                     } else {
                        line.append(colored(" | Infection Active: N/A", 9079434));
                     }

                     messages.add(line);
                     messages.add(buildTierThresholdLine(currentTier, tierCap, totalChunks, points));
                  }
               }
            }

            messages.add(Component.literal(""));
            messages.add(colored("=== Dulling Evolutions ===", 11171839));

            for (String evoId : DullingEvolutionManager.ALL_EVOLUTIONS) {
               boolean unlocked = DullingEvolutionManager.isUnlocked(server, evoId);
               MutableComponent line = Component.literal("");
               line.append(colored(displayNameForEvolution(evoId), evolutionColor(evoId)));
               line.append(colored(": ", 14211288));
               line.append(colored(unlocked ? "Unlocked" : "Locked", unlocked ? 5635925 : 16724787));
               messages.add(line);
            }

            messages.add(Component.literal(""));
            messages.add(buildGlobalStateLine(overworld, worldData));
            messages.add(Component.literal(""));
            messages.add(colored("Scroll up in chat to view more info.", 9079434));
            return messages;
         }
      }
   }

   private static Component buildTierThresholdLine(int currentTier, int tierCap, int currentChunks, int currentPoints) {
      MutableComponent line = Component.literal("");
      line.append(colored("  ", 9079434));
      if (currentTier >= tierCap) {
         int chunkRequirement = DullingWorldData.getChunkRequirementForTier(tierCap);
         int pointRequirement = DullingWorldData.getPointRequirementForTier(tierCap);
         line.append(colored("Max tier reached at ", 9079434));
         line.append(colored(String.valueOf(chunkRequirement), 7651580));
         line.append(colored(" chunks and ", 9079434));
         line.append(colored(String.valueOf(pointRequirement), 16765514));
         line.append(colored(" points.", 9079434));
         return line;
      } else {
         int nextTier = currentTier + 1;
         int chunkRequirement = DullingWorldData.getChunkRequirementForTier(nextTier);
         int pointRequirement = DullingWorldData.getPointRequirementForTier(nextTier);
         line.append(colored("Next tier ", 9079434));
         line.append(colored(String.valueOf(nextTier), tierColor(nextTier)));
         line.append(colored(" at ", 9079434));
         line.append(colored(currentChunks + "/" + chunkRequirement, 7651580));
         line.append(colored(" chunks and ", 9079434));
         line.append(colored(currentPoints + "/" + pointRequirement, 16765514));
         line.append(colored(" points.", 9079434));
         return line;
      }
   }

   private static Component buildGlobalStateLine(ServerLevel overworld, DullingWorldData worldData) {
      MutableComponent line = Component.literal("");
      line.append(colored("Global States: ", 11171839));
      line.append(colored("Eclipse Active: ", 9079434));
      line.append(yesNo(worldData.isEclipseModeActive()));
      line.append(colored(". ", 9079434));
      line.append(colored("Armageddon Active: ", 9079434));
      line.append(yesNo(InfectionStateData.isArmageddonActiveGlobal(overworld)));
      line.append(colored(". ", 9079434));
      line.append(colored("Overworld Infection Active: ", 9079434));
      line.append(yesNo(InfectionStateData.isInfectionActive(overworld)));
      line.append(colored(".", 9079434));
      return line;
   }

   private static MutableComponent yesNo(boolean value) {
      return colored(value ? "Yes" : "No", value ? 5635925 : 16724787);
   }

   private static MutableComponent colored(String text, int rgb) {
      return Component.literal(text).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb)));
   }

   private static int tierColor(int tier) {
      return switch (tier) {
         case 1 -> 10526880;
         case 2 -> 16765514;
         case 3 -> 16747562;
         case 4 -> 11550762;
         case 5 -> 7995422;
         case 6 -> 13684944;
         default -> 8421504;
      };
   }

   private static int dimensionColor(ResourceLocation dimId) {
      if (dimId == null) {
         return 14211288;
      } else if (Level.OVERWORLD.location().equals(dimId)) {
         return 3199136;
      } else if (Level.NETHER.location().equals(dimId)) {
         return 11550768;
      } else if (Level.END.location().equals(dimId)) {
         return 11563263;
      } else {
         String path = dimId.getPath();
         if ("lost_interfold".equals(path)) {
            return 3158064;
         } else if (!"heart_of_the_dulling".equals(path) && !"the_heart_of_the_dulling".equals(path)) {
            int hash = dimId.toString().hashCode();
            int r = 80 + (hash >> 16 & 127);
            int g = 80 + (hash >> 8 & 127);
            int b = 80 + (hash & 127);
            return r << 16 | g << 8 | b;
         } else {
            return 14205072;
         }
      }
   }

   private static String displayNameForEvolution(String evoId) {
      if ("fire_adapted".equals(evoId)) {
         return "Fire Resistance Evolution";
      } else if ("sculk_mastery".equals(evoId)) {
         return "Sculk Symbiosis Evolution";
      } else if ("enchantment_mastery".equals(evoId)) {
         return "Enchantment Mastery Evolution";
      } else if ("vampirism_harvest".equals(evoId)) {
         return "Vampirism Harvest Evolution";
      } else {
         return "shadow_shell".equals(evoId) ? "Shadow Shell Evolution" : prettifyEvolutionId(evoId) + " Evolution";
      }
   }

   private static int evolutionColor(String evoId) {
      if ("fire_adapted".equals(evoId)) {
         return 16755200;
      } else if ("sculk_mastery".equals(evoId)) {
         return 54998;
      } else if ("enchantment_mastery".equals(evoId)) {
         return 11141375;
      } else if ("vampirism_harvest".equals(evoId)) {
         return 11141120;
      } else {
         return "shadow_shell".equals(evoId) ? 3158064 : 14211288;
      }
   }

   private static String prettifyEvolutionId(String id) {
      if (id != null && !id.isEmpty()) {
         String[] parts = id.split("_+");
         StringBuilder out = new StringBuilder();

         for (String part : parts) {
            if (part != null && !part.isEmpty()) {
               if (out.length() > 0) {
                  out.append(' ');
               }

               char first = part.charAt(0);
               String rest = part.length() > 1 ? part.substring(1).toLowerCase() : "";
               out.append(Character.toUpperCase(first)).append(rest);
            }
         }

         return out.length() == 0 ? "Unknown" : out.toString();
      } else {
         return "Unknown";
      }
   }

   private static String prettifyDimensionName(ResourceLocation dimId) {
      String path = dimId.getPath();
      if (path != null && !path.isEmpty()) {
         if (!path.contains("_")) {
            return Character.toUpperCase(path.charAt(0)) + path.substring(1);
         } else {
            String[] parts = path.split("_+");
            StringBuilder out = new StringBuilder();

            for (String part : parts) {
               if (part != null && !part.isEmpty()) {
                  if (out.length() > 0) {
                     out.append(' ');
                  }

                  char first = part.charAt(0);
                  String rest = part.length() > 1 ? part.substring(1).toLowerCase() : "";
                  out.append(Character.toUpperCase(first)).append(rest);
               }
            }

            return out.length() == 0 ? "Unknown Dimension" : out.toString();
         }
      } else {
         return "Unknown Dimension";
      }
   }

   private static boolean isExcludedDimension(ResourceLocation dimId) {
      String p = dimId.getPath();
      return "lost_interfold".equals(p) || "heart_of_the_dulling".equals(p) || "the_heart_of_the_dulling".equals(p);
   }

   private static boolean isHiddenDimension(ResourceLocation dimId) {
      String p = dimId.getPath();
      return "yvxzlight".equals(p) || "emptiness".equals(p);
   }
}
