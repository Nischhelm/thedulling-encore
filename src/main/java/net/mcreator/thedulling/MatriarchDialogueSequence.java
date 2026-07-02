package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class MatriarchDialogueSequence {
   private final String id;
   private final boolean repeatable;
   private final BiPredicate<ServerLevel, ServerPlayer> availability;
   private final BiConsumer<ServerLevel, ServerPlayer> onStart;
   private final BiConsumer<ServerLevel, ServerPlayer> onFinish;
   private final List<MatriarchDialogueStep> steps;

   private MatriarchDialogueSequence(
      String id,
      boolean repeatable,
      BiPredicate<ServerLevel, ServerPlayer> availability,
      BiConsumer<ServerLevel, ServerPlayer> onStart,
      BiConsumer<ServerLevel, ServerPlayer> onFinish,
      List<MatriarchDialogueStep> steps
   ) {
      this.id = id;
      this.repeatable = repeatable;
      this.availability = availability;
      this.onStart = onStart;
      this.onFinish = onFinish;
      this.steps = Collections.unmodifiableList(new ArrayList<>(steps));
   }

   public String getId() {
      return this.id;
   }

   public boolean isRepeatable() {
      return this.repeatable;
   }

   public boolean isAvailable(ServerLevel level, ServerPlayer player) {
      return this.availability.test(level, player);
   }

   public void runOnStart(ServerLevel level, ServerPlayer player) {
      this.onStart.accept(level, player);
   }

   public void runOnFinish(ServerLevel level, ServerPlayer player) {
      this.onFinish.accept(level, player);
   }

   public List<MatriarchDialogueStep> getSteps() {
      return this.steps;
   }

   public static MatriarchDialogueSequence.Builder builder(String id) {
      return new MatriarchDialogueSequence.Builder(id);
   }

   public static class Builder {
      private final String id;
      private boolean repeatable = false;
      private BiPredicate<ServerLevel, ServerPlayer> availability = (level, player) -> true;
      private BiConsumer<ServerLevel, ServerPlayer> onStart = (level, player) -> {
      };
      private BiConsumer<ServerLevel, ServerPlayer> onFinish = (level, player) -> {
      };
      private final List<MatriarchDialogueStep> steps = new ArrayList<>();

      private Builder(String id) {
         this.id = id;
      }

      public MatriarchDialogueSequence.Builder repeatable() {
         this.repeatable = true;
         return this;
      }

      public MatriarchDialogueSequence.Builder availableWhen(BiPredicate<ServerLevel, ServerPlayer> availability) {
         this.availability = availability;
         return this;
      }

      public MatriarchDialogueSequence.Builder onStart(BiConsumer<ServerLevel, ServerPlayer> onStart) {
         this.onStart = onStart;
         return this;
      }

      public MatriarchDialogueSequence.Builder onFinish(BiConsumer<ServerLevel, ServerPlayer> onFinish) {
         this.onFinish = onFinish;
         return this;
      }

      public MatriarchDialogueSequence.Builder step(MatriarchDialogueStep step) {
         this.steps.add(step);
         return this;
      }

      public MatriarchDialogueSequence.Builder message(String message) {
         this.steps.add(MatriarchDialogueStep.message(message));
         return this;
      }

      public MatriarchDialogueSequence.Builder message(String message, int delayAfterTicks) {
         this.steps.add(MatriarchDialogueStep.message(message, delayAfterTicks));
         return this;
      }

      public MatriarchDialogueSequence.Builder action(BiConsumer<ServerLevel, ServerPlayer> action) {
         this.steps.add(MatriarchDialogueStep.action(action));
         return this;
      }

      public MatriarchDialogueSequence.Builder action(BiConsumer<ServerLevel, ServerPlayer> action, int delayAfterTicks) {
         this.steps.add(MatriarchDialogueStep.action(action, delayAfterTicks));
         return this;
      }

      public MatriarchDialogueSequence build() {
         return new MatriarchDialogueSequence(this.id, this.repeatable, this.availability, this.onStart, this.onFinish, this.steps);
      }
   }
}
