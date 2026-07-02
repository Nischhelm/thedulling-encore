package net.mcreator.thedulling.world;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public class RollingEventData extends SavedData {
   private static final String DATA_NAME = "thedulling_rolling_event";
   public int state = 0;
   public long nextMusicStopTime = -1L;
   public boolean unlocked = false;
   public long unlockGameTime = -1L;
   public long nextTriggerTime = -1L;
   public long stateStartTime = -1L;
   public long eventEndTime = -1L;
   public long nextLoopTime = -1L;
   public boolean forcedByCommand = false;

   public static RollingEventData get(ServerLevel level) {
      ServerLevel overworld = level.dimension().equals(Level.OVERWORLD) ? level : level.getServer().overworld();
      return (RollingEventData)overworld.getDataStorage().computeIfAbsent(RollingEventData::load, RollingEventData::new, "thedulling_rolling_event");
   }

   public static RollingEventData load(CompoundTag tag) {
      RollingEventData d = new RollingEventData();
      d.state = tag.getInt("State");
      d.unlocked = tag.getBoolean("Unlocked");
      d.unlockGameTime = tag.contains("UnlockGameTime") ? tag.getLong("UnlockGameTime") : -1L;
      d.nextTriggerTime = tag.contains("NextTriggerTime") ? tag.getLong("NextTriggerTime") : -1L;
      d.stateStartTime = tag.contains("StateStartTime") ? tag.getLong("StateStartTime") : -1L;
      d.eventEndTime = tag.contains("EventEndTime") ? tag.getLong("EventEndTime") : -1L;
      d.nextLoopTime = tag.contains("NextLoopTime") ? tag.getLong("NextLoopTime") : -1L;
      d.nextMusicStopTime = tag.contains("NextMusicStopTime") ? tag.getLong("NextMusicStopTime") : -1L;
      d.forcedByCommand = tag.getBoolean("ForcedByCommand");
      return d;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putInt("State", this.state);
      tag.putBoolean("Unlocked", this.unlocked);
      tag.putLong("UnlockGameTime", this.unlockGameTime);
      tag.putLong("NextTriggerTime", this.nextTriggerTime);
      tag.putLong("StateStartTime", this.stateStartTime);
      tag.putLong("EventEndTime", this.eventEndTime);
      tag.putLong("NextLoopTime", this.nextLoopTime);
      tag.putLong("NextMusicStopTime", this.nextMusicStopTime);
      tag.putBoolean("ForcedByCommand", this.forcedByCommand);
      return tag;
   }
}
