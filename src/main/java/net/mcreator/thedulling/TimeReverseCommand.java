package net.mcreator.thedulling;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class TimeReverseCommand {
   private TimeReverseCommand() {
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingtimereverse")
                  .requires(source -> source.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("start").executes(context -> startSelf((CommandSourceStack)context.getSource())))
                     .then(
                        Commands.argument("target", EntityArgument.player())
                           .executes(context -> startTarget((CommandSourceStack)context.getSource(), EntityArgument.getPlayer(context, "target")))
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("stop").executes(context -> stopSelf((CommandSourceStack)context.getSource())))
                  .then(
                     Commands.argument("target", EntityArgument.player())
                        .executes(context -> stopTarget((CommandSourceStack)context.getSource(), EntityArgument.getPlayer(context, "target")))
                  )
            )
      );
   }

   private static int startSelf(CommandSourceStack source) throws CommandSyntaxException {
      ServerPlayer player = source.getPlayerOrException();
      return startTarget(source, player);
   }

   private static int startTarget(CommandSourceStack source, ServerPlayer target) {
      boolean started = TimeReverseManager.startTimer(target);
      if (started) {
         source.sendSuccess(() -> Component.literal("Started time reversal timer for " + target.getGameProfile().getName() + "."), true);
         return 1;
      } else {
         source.sendFailure(
            Component.literal("Could not start time reversal timer for " + target.getGameProfile().getName() + ". They may already have an active timer.")
         );
         return 0;
      }
   }

   private static int stopSelf(CommandSourceStack source) throws CommandSyntaxException {
      ServerPlayer player = source.getPlayerOrException();
      return stopTarget(source, player);
   }

   private static int stopTarget(CommandSourceStack source, ServerPlayer target) {
      boolean stopped = TimeReverseManager.forceStop(target);
      if (stopped) {
         source.sendSuccess(() -> Component.literal("Stopped time reversal for " + target.getGameProfile().getName() + "."), true);
         return 1;
      } else {
         source.sendFailure(Component.literal(target.getGameProfile().getName() + " does not have an active time reversal timer."));
         return 0;
      }
   }
}
