package net.mcreator.thedulling;

import net.minecraft.server.level.ServerPlayer;

public abstract class MatriarchQuest {
   private final String id;
   private final String displayName;

   protected MatriarchQuest(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public abstract String getProgressLine(ServerPlayer var1);

   public abstract boolean isObjectiveComplete(ServerPlayer var1);

   public abstract boolean consumeTurnIn(ServerPlayer var1);
}
