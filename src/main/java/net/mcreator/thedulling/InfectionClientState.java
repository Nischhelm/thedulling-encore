package net.mcreator.thedulling;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class InfectionClientState {
   private static volatile boolean active = false;
   private static volatile boolean armageddonActive = false;
   private static final Map<ResourceLocation, Boolean> dimensionStates = new ConcurrentHashMap<>();

   private InfectionClientState() {
   }

   public static boolean isActive() {
      return active;
   }

   public static void setActive(boolean value) {
      active = value;
   }

   public static boolean isActive(ResourceKey<Level> dimension) {
      return dimension != null && isActive(dimension.location());
   }

   public static void setActive(ResourceKey<Level> dimension, boolean value) {
      if (dimension != null) {
         setActive(dimension.location(), value);
      }
   }

   public static boolean isActive(ResourceLocation dimensionId) {
      if (dimensionId == null) {
         return false;
      } else if (Level.OVERWORLD.location().equals(dimensionId)) {
         return active;
      } else {
         return !usesInfectionState(dimensionId) ? false : dimensionStates.getOrDefault(dimensionId, true);
      }
   }

   public static void setActive(ResourceLocation dimensionId, boolean value) {
      if (dimensionId != null) {
         if (Level.OVERWORLD.location().equals(dimensionId)) {
            active = value;
         } else if (!usesInfectionState(dimensionId)) {
            dimensionStates.remove(dimensionId);
         } else {
            if (value) {
               dimensionStates.remove(dimensionId);
            } else {
               dimensionStates.put(dimensionId, false);
            }
         }
      }
   }

   public static boolean isArmageddonActive() {
      return armageddonActive;
   }

   public static void setArmageddonActive(boolean value) {
      armageddonActive = value;
   }

   public static boolean toggleArmageddonActive() {
      armageddonActive = !armageddonActive;
      return armageddonActive;
   }

   public static boolean isArmageddonActive(ResourceKey<Level> dimension) {
      return dimension != null && isArmageddonActive(dimension.location());
   }

   public static boolean isArmageddonActive(ResourceLocation dimensionId) {
      return dimensionId == null ? false : Level.OVERWORLD.location().equals(dimensionId) && armageddonActive;
   }

   public static void setArmageddonActive(ResourceKey<Level> dimension, boolean value) {
      if (dimension != null) {
         setArmageddonActive(dimension.location(), value);
      }
   }

   public static void setArmageddonActive(ResourceLocation dimensionId, boolean value) {
      if (dimensionId != null) {
         if (Level.OVERWORLD.location().equals(dimensionId)) {
            armageddonActive = value;
         }
      }
   }

   public static void clearDimension(ResourceKey<Level> dimension) {
      if (dimension != null) {
         clearDimension(dimension.location());
      }
   }

   public static void clearDimension(ResourceLocation dimensionId) {
      if (dimensionId != null) {
         if (Level.OVERWORLD.location().equals(dimensionId)) {
            active = false;
            armageddonActive = false;
         } else {
            dimensionStates.remove(dimensionId);
         }
      }
   }

   public static void clearAll() {
      active = false;
      armageddonActive = false;
      dimensionStates.clear();
   }

   private static boolean usesInfectionState(ResourceLocation dimensionId) {
      return Level.OVERWORLD.location().equals(dimensionId) ? true : !"thedulling".equals(dimensionId.getNamespace());
   }
}
