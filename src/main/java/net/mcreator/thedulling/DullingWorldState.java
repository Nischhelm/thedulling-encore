package net.mcreator.thedulling;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class DullingWorldState extends SavedData {
   private static final String NAME = "thedulling_world_state";
   public boolean snowstorm = false;
   public boolean deadFoliage = false;

   public static DullingWorldState load(CompoundTag tag) {
      DullingWorldState s = new DullingWorldState();
      s.snowstorm = tag.getBoolean("Snowstorm");
      s.deadFoliage = tag.getBoolean("DeadFoliage");
      return s;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putBoolean("Snowstorm", this.snowstorm);
      tag.putBoolean("DeadFoliage", this.deadFoliage);
      return tag;
   }

   public static DullingWorldState get(ServerLevel level) {
      return (DullingWorldState)level.getDataStorage().computeIfAbsent(DullingWorldState::load, DullingWorldState::new, "thedulling_world_state");
   }
}
