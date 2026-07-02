package net.mcreator.thedulling.world;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class RollingEventCommand {
   private static final int DAY_TICKS = 24000;
   private static final int MIN_GAP_TICKS = 48000;
   private static final int MAX_GAP_TICKS = 96000;
   private static final ResourceLocation LOONBOON_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "loonboon");

   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingrollingevent")
                  .requires(src -> src.hasPermission(2)))
               .then(Commands.literal("on").executes(ctx -> {
                  CommandSourceStack src = (CommandSourceStack)ctx.getSource();
                  MinecraftServer server = src.getServer();
                  ServerLevel overworld = server.overworld();
                  RollingEventData data = RollingEventData.get(overworld);
                  long now = overworld.getGameTime();
                  if (data.state != 0) {
                     src.sendSuccess(() -> Component.literal("RollingEvent is already running."), false);
                     return 1;
                  } else {
                     if (!data.unlocked) {
                        data.unlocked = true;
                        data.unlockGameTime = now;
                     }

                     data.nextTriggerTime = Long.MAX_VALUE;
                     broadcast(overworld, messageWithStyledRolling(" is coming..."));
                     data.forcedByCommand = true;
                     data.state = 1;
                     data.stateStartTime = now;
                     data.eventEndTime = -1L;
                     data.nextLoopTime = -1L;
                     data.nextMusicStopTime = -1L;
                     data.setDirty();
                     src.sendSuccess(() -> Component.literal("RollingEvent forced ON."), false);
                     return 1;
                  }
               })))
            .then(Commands.literal("off").executes(ctx -> {
               CommandSourceStack src = (CommandSourceStack)ctx.getSource();
               MinecraftServer server = src.getServer();
               ServerLevel overworld = server.overworld();
               RollingEventData data = RollingEventData.get(overworld);
               long now = overworld.getGameTime();
               if (data.state == 0) {
                  src.sendSuccess(() -> Component.literal("RollingEvent is not running."), false);
                  return 1;
               } else {
                  stopLoonboonForAll(overworld);
                  broadcast(overworld, messageWithStyledRolling(" has ended..."));
                  data.nextTriggerTime = now + randomBetween(overworld.getRandom(), 48000, 96000);
                  data.state = 0;
                  data.stateStartTime = -1L;
                  data.eventEndTime = -1L;
                  data.nextLoopTime = -1L;
                  data.nextMusicStopTime = -1L;
                  data.setDirty();
                  src.sendSuccess(() -> Component.literal("RollingEvent forced OFF."), false);
                  return 1;
               }
            }))
      );
   }

   private static Component rollingStyled() {
      return Component.literal("The Rolling").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD});
   }

   private static Component messageWithStyledRolling(String suffix) {
      return Component.empty().append(rollingStyled()).append(Component.literal(suffix));
   }

   private static void broadcast(ServerLevel overworld, Component msg) {
      overworld.getServer().getPlayerList().broadcastSystemMessage(msg, false);
   }

   private static void stopLoonboonForAll(ServerLevel overworld) {
      for (ServerPlayer sp : overworld.getServer().getPlayerList().getPlayers()) {
         sp.connection.send(new ClientboundStopSoundPacket(LOONBOON_ID, null));
      }
   }

   private static long randomBetween(RandomSource r, int minInclusive, int maxInclusive) {
      return maxInclusive <= minInclusive ? (long)minInclusive : (long)minInclusive + (long)r.nextInt(maxInclusive - minInclusive + 1);
   }
}
