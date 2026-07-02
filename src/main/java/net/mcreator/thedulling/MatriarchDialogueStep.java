package net.mcreator.thedulling;

import java.util.function.BiConsumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class MatriarchDialogueStep {
   private final String message;
   private final BiConsumer<ServerLevel, ServerPlayer> action;
   private final int delayAfterTicks;

   private MatriarchDialogueStep(String message, BiConsumer<ServerLevel, ServerPlayer> action, int delayAfterTicks) {
      this.message = message;
      this.action = action;
      this.delayAfterTicks = Math.max(0, delayAfterTicks);
   }

   public static MatriarchDialogueStep message(String message) {
      return new MatriarchDialogueStep(message, null, 20);
   }

   public static MatriarchDialogueStep message(String message, int delayAfterTicks) {
      return new MatriarchDialogueStep(message, null, delayAfterTicks);
   }

   public static MatriarchDialogueStep action(BiConsumer<ServerLevel, ServerPlayer> action) {
      return new MatriarchDialogueStep(null, action, 0);
   }

   public static MatriarchDialogueStep action(BiConsumer<ServerLevel, ServerPlayer> action, int delayAfterTicks) {
      return new MatriarchDialogueStep(null, action, delayAfterTicks);
   }

   public void run(ServerLevel level, ServerPlayer player) {
      if (this.message != null && !this.message.isEmpty()) {
         MatriarchDialogueManager.sendMatriarchMessage(player, this.message);
      }

      if (this.action != null) {
         this.action.accept(level, player);
      }
   }

   public int getDelayAfterTicks() {
      return this.delayAfterTicks;
   }
}
