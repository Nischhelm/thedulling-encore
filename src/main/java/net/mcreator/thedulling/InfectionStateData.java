package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public class InfectionStateData extends SavedData {
   private static final String DATA_NAME = "thedulling_infection_state";
   private static final String OVERWORLD_TAG = "InfectionActive";
   private static final String OVERWORLD_EVER_TAG = "OverworldInfectionEverActivated";
   private static final String ARMAGEDDON_ACTIVE_TAG = "ArmageddonActive";
   private static final String DIMENSION_STATES_TAG = "DimensionInfectionStates";
   private boolean infectionActive = false;
   private boolean armageddonActive = false;
   private boolean overworldInfectionEverActivated = false;
   private final Map<ResourceLocation, Boolean> dimensionInfectionStates = new HashMap<>();

   public static InfectionStateData get(ServerLevel level) {
      ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
      if (overworld == null) {
         throw new IllegalStateException("Overworld not present while accessing InfectionStateData");
      } else {
         return (InfectionStateData)overworld.getDataStorage().computeIfAbsent(InfectionStateData::load, InfectionStateData::new, "thedulling_infection_state");
      }
   }

   private static InfectionStateData load(CompoundTag tag) {
      InfectionStateData data = new InfectionStateData();
      if (tag.contains("InfectionActive")) {
         data.infectionActive = tag.getBoolean("InfectionActive");
      }

      if (tag.contains("ArmageddonActive")) {
         data.armageddonActive = tag.getBoolean("ArmageddonActive");
      }

      if (tag.contains("OverworldInfectionEverActivated")) {
         data.overworldInfectionEverActivated = tag.getBoolean("OverworldInfectionEverActivated");
      } else if (data.infectionActive) {
         data.overworldInfectionEverActivated = true;
      }

      if (tag.contains("DimensionInfectionStates")) {
         CompoundTag dimTag = tag.getCompound("DimensionInfectionStates");

         for (String key : dimTag.getAllKeys()) {
            ResourceLocation dimId = ResourceLocation.tryParse(key);
            if (dimId != null && usesInfectionState(dimId) && !Level.OVERWORLD.location().equals(dimId)) {
               data.dimensionInfectionStates.put(dimId, dimTag.getBoolean(key));
            }
         }
      }

      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putBoolean("InfectionActive", this.infectionActive);
      tag.putBoolean("ArmageddonActive", this.armageddonActive);
      tag.putBoolean("OverworldInfectionEverActivated", this.overworldInfectionEverActivated);
      CompoundTag dimTag = new CompoundTag();

      for (Entry<ResourceLocation, Boolean> entry : this.dimensionInfectionStates.entrySet()) {
         ResourceLocation dimId = entry.getKey();
         Boolean valueObj = entry.getValue();
         boolean value = valueObj != null && valueObj;
         if (usesInfectionState(dimId) && !Level.OVERWORLD.location().equals(dimId) && !value) {
            dimTag.putBoolean(dimId.toString(), false);
         }
      }

      tag.put("DimensionInfectionStates", dimTag);
      return tag;
   }

   public boolean getInfectionActive() {
      return this.infectionActive;
   }

   public void setInfectionActive(boolean active) {
      boolean changed = false;
      if (this.infectionActive != active) {
         this.infectionActive = active;
         changed = true;
      }

      if (active && !this.overworldInfectionEverActivated) {
         this.overworldInfectionEverActivated = true;
         changed = true;
      }

      if (changed) {
         this.setDirty();
      }
   }

   public boolean hasOverworldInfectionEverActivated() {
      return this.overworldInfectionEverActivated;
   }

   public boolean getInfectionActive(ServerLevel level) {
      if (level == null) {
         return false;
      } else if (!usesInfectionState(level)) {
         return false;
      } else {
         return level.dimension().equals(Level.OVERWORLD)
            ? this.infectionActive
            : this.dimensionInfectionStates.getOrDefault(level.dimension().location(), true);
      }
   }

   public void setInfectionActiveForLevel(ServerLevel level, boolean active) {
      if (level != null) {
         if (!usesInfectionState(level)) {
            this.dimensionInfectionStates.remove(level.dimension().location());
         } else if (level.dimension().equals(Level.OVERWORLD)) {
            this.setInfectionActive(active);
         } else {
            ResourceLocation dimId = level.dimension().location();
            boolean oldValue = this.dimensionInfectionStates.getOrDefault(dimId, true);
            if (oldValue != active) {
               if (active) {
                  this.dimensionInfectionStates.remove(dimId);
               } else {
                  this.dimensionInfectionStates.put(dimId, false);
               }

               this.setDirty();
            }
         }
      }
   }

   public boolean getArmageddonActive() {
      return this.armageddonActive;
   }

   public boolean getArmageddonActive(ServerLevel level) {
      return level != null && level.dimension().equals(Level.OVERWORLD) && this.armageddonActive;
   }

   public boolean setArmageddonActive(boolean active) {
      if (this.armageddonActive == active) {
         return false;
      } else {
         this.armageddonActive = active;
         this.setDirty();
         return true;
      }
   }

   public boolean setArmageddonActiveForLevelInstance(ServerLevel level, boolean active) {
      if (level == null) {
         return false;
      } else {
         return !level.dimension().equals(Level.OVERWORLD) ? false : this.setArmageddonActive(active);
      }
   }

   public boolean toggleArmageddonActive() {
      this.setArmageddonActive(!this.armageddonActive);
      return this.armageddonActive;
   }

   public boolean toggleArmageddonActiveForLevelInstance(ServerLevel level) {
      return level != null && level.dimension().equals(Level.OVERWORLD) ? this.toggleArmageddonActive() : false;
   }

   public static boolean isInfectionActive(ServerLevel level) {
      return get(level).getInfectionActive(level);
   }

   public static void setInfectionActive(ServerLevel level, boolean active) {
      get(level).setInfectionActiveForLevel(level, active);
   }

   public static boolean hasOverworldInfectionEverActivated(ServerLevel level) {
      return get(level).hasOverworldInfectionEverActivated();
   }

   public static boolean isArmageddonActive(ServerLevel level) {
      return get(level).getArmageddonActive(level);
   }

   public static boolean isArmageddonActiveGlobal(ServerLevel level) {
      return get(level).getArmageddonActive();
   }

   public static void setArmageddonActive(ServerLevel level, boolean active) {
      if (level != null) {
         InfectionStateData data = get(level);
         boolean changed = data.setArmageddonActive(active);
         if (changed) {
            ArmageddonManager.onArmageddonStateChanged(level.getServer(), active);
         }
      }
   }

   public static void setArmageddonActiveForLevel(ServerLevel level, boolean active) {
      if (level != null && level.dimension().equals(Level.OVERWORLD)) {
         InfectionStateData data = get(level);
         boolean changed = data.setArmageddonActiveForLevelInstance(level, active);
         if (changed) {
            ArmageddonManager.onArmageddonStateChanged(level.getServer(), active);
         }
      }
   }

   public static boolean toggleArmageddonActive(ServerLevel level) {
      if (level == null) {
         return false;
      } else {
         InfectionStateData data = get(level);
         boolean oldValue = data.getArmageddonActive();
         boolean newValue = data.toggleArmageddonActive();
         if (oldValue != newValue) {
            ArmageddonManager.onArmageddonStateChanged(level.getServer(), newValue);
         }

         return newValue;
      }
   }

   public static boolean toggleArmageddonActiveForLevel(ServerLevel level) {
      if (level != null && level.dimension().equals(Level.OVERWORLD)) {
         InfectionStateData data = get(level);
         boolean oldValue = data.getArmageddonActive();
         boolean newValue = data.toggleArmageddonActiveForLevelInstance(level);
         if (oldValue != newValue) {
            ArmageddonManager.onArmageddonStateChanged(level.getServer(), newValue);
         }

         return newValue;
      } else {
         return false;
      }
   }

   public static boolean usesInfectionState(ServerLevel level) {
      return level == null ? false : usesInfectionState(level.dimension().location());
   }

   private static boolean usesInfectionState(ResourceLocation dimensionId) {
      if (dimensionId == null) {
         return false;
      } else {
         return Level.OVERWORLD.location().equals(dimensionId) ? true : !"thedulling".equals(dimensionId.getNamespace());
      }
   }
}
