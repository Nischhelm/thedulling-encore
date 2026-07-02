package net.mcreator.thedulling.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.mcreator.thedulling.world.VanityRumbleManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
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
public class VanityRumbleTestCommand {
   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingrumble").requires(src -> src.hasPermission(2)))
               .then(
                  ((RequiredArgumentBuilder)Commands.argument("radius", IntegerArgumentType.integer(1, 128))
                        .executes(ctx -> run((CommandSourceStack)ctx.getSource(), IntegerArgumentType.getInteger(ctx, "radius"), 60)))
                     .then(
                        Commands.argument("durationTicks", IntegerArgumentType.integer(1, 12000))
                           .executes(
                              ctx -> run(
                                    (CommandSourceStack)ctx.getSource(),
                                    IntegerArgumentType.getInteger(ctx, "radius"),
                                    IntegerArgumentType.getInteger(ctx, "durationTicks")
                                 )
                           )
                     )
               )
         );
   }

   private static int run(CommandSourceStack source, int radius, int durationTicks) {
      try {
         ServerPlayer player = source.getPlayerOrException();
         VanityRumbleManager.Settings s = VanityRumbleManager.Settings.defaults().radius(radius).durationTicks(durationTicks);
         VanityRumbleManager.start(player.serverLevel(), player.blockPosition(), s);
         source.sendSuccess(() -> Component.literal("Vanity rumble started. radius=" + radius + ", durationTicks=" + durationTicks), true);
         if (radius >= 25) {
            source.sendSuccess(() -> Component.literal("Warning: large radius spawns many BlockDisplays and may lag."), false);
         }

         return 1;
      } catch (Exception var5) {
         source.sendFailure(Component.literal("Failed to start rumble: " + var5.getMessage()));
         return 0;
      }
   }
}
