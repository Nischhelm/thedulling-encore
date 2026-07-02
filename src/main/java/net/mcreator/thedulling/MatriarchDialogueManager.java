package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class MatriarchDialogueManager {
   private static final Map<UUID, MatriarchDialogueManager.ActiveDialogueSession> ACTIVE_DIALOGUES = new HashMap<>();
   private static final String SEEN_KEY_PREFIX = "thedulling_matriarch_seen_";
   private static final int SPEAKER_COLOR = 15243822;
   private static final int BODY_COLOR = 3794783;

   public static boolean tryStartDialogue(ServerPlayer player) {
      if (player == null || !(player.level() instanceof ServerLevel serverLevel)) {
         return false;
      } else if (isDialogueActive(player)) {
         return false;
      } else {
         MatriarchQuestManager.prepareReadyQuestTurnIn(player);
         MatriarchDialogueSequence sequence = MatriarchDialogueRegistry.getNextSequence(serverLevel, player);
         if (sequence == null) {
            return false;
         } else {
            MatriarchDialogueManager.ActiveDialogueSession session = new MatriarchDialogueManager.ActiveDialogueSession(sequence);
            ACTIVE_DIALOGUES.put(player.getUUID(), session);
            session.start(serverLevel, player);
            if (session.isFinished()) {
               ACTIVE_DIALOGUES.remove(player.getUUID());
            }

            return true;
         }
      }
   }

   public static boolean isDialogueActive(ServerPlayer player) {
      return ACTIVE_DIALOGUES.containsKey(player.getUUID());
   }

   public static boolean hasSeenSequence(ServerPlayer player, String sequenceId) {
      return player.getPersistentData().getBoolean("thedulling_matriarch_seen_" + sequenceId);
   }

   public static void markSeenSequence(ServerPlayer player, String sequenceId) {
      player.getPersistentData().putBoolean("thedulling_matriarch_seen_" + sequenceId, true);
   }

   public static void sendMatriarchMessage(ServerPlayer player, String text) {
      MutableComponent message = Component.empty()
         .append(Component.literal("<The Matriarch> ").withStyle(style -> style.withColor(TextColor.fromRgb(15243822))))
         .append(Component.literal(text).withStyle(style -> style.withColor(TextColor.fromRgb(3794783))));
      player.sendSystemMessage(message);
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         Iterator<Entry<UUID, MatriarchDialogueManager.ActiveDialogueSession>> iterator = ACTIVE_DIALOGUES.entrySet().iterator();

         while (iterator.hasNext()) {
            Entry<UUID, MatriarchDialogueManager.ActiveDialogueSession> entry = iterator.next();
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player != null && player.level() instanceof ServerLevel serverLevel) {
               MatriarchDialogueManager.ActiveDialogueSession session = entry.getValue();
               session.tick(serverLevel, player);
               if (session.isFinished()) {
                  iterator.remove();
               }
            } else {
               iterator.remove();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
      ACTIVE_DIALOGUES.remove(event.getEntity().getUUID());
   }

   private static class ActiveDialogueSession {
      private final MatriarchDialogueSequence sequence;
      private int stepIndex = 0;
      private int waitTicks = 0;
      private boolean started = false;
      private boolean finished = false;

      private ActiveDialogueSession(MatriarchDialogueSequence sequence) {
         this.sequence = sequence;
      }

      public void start(ServerLevel level, ServerPlayer player) {
         if (!this.started && !this.finished) {
            this.started = true;
            this.sequence.runOnStart(level, player);
            this.processReadySteps(level, player);
         }
      }

      public void tick(ServerLevel level, ServerPlayer player) {
         if (this.started && !this.finished) {
            if (this.waitTicks > 0) {
               this.waitTicks--;
            }

            if (this.waitTicks <= 0) {
               this.processReadySteps(level, player);
            }
         }
      }

      private void processReadySteps(ServerLevel level, ServerPlayer player) {
         int safety = 0;

         while (!this.finished && this.waitTicks <= 0 && safety++ < 256) {
            if (this.stepIndex >= this.sequence.getSteps().size()) {
               this.sequence.runOnFinish(level, player);
               MatriarchDialogueManager.markSeenSequence(player, this.sequence.getId());
               this.finished = true;
               return;
            }

            MatriarchDialogueStep step = this.sequence.getSteps().get(this.stepIndex++);
            step.run(level, player);
            this.waitTicks = step.getDelayAfterTicks();
         }
      }

      public boolean isFinished() {
         return this.finished;
      }
   }
}
