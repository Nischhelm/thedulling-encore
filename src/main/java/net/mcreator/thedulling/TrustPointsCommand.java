package net.mcreator.thedulling;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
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
public final class TrustPointsCommand {
   private TrustPointsCommand() {
   }

   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dulling_gorelicktrustpoints")
                  .requires(src -> src.hasPermission(2)))
               .executes(ctx -> {
                  CommandSourceStack src = (CommandSourceStack)ctx.getSource();
                  ServerPlayer p = src.getPlayerOrException();
                  int cur = GorelickTrust.getTrust(p);
                  src.sendSuccess(() -> Component.literal("Gorelick trust: " + cur), false);
                  return 1;
               }))
            .then(Commands.argument("value", IntegerArgumentType.integer()).executes(ctx -> {
               CommandSourceStack src = (CommandSourceStack)ctx.getSource();

               ServerPlayer p;
               try {
                  p = src.getPlayerOrException();
               } catch (CommandSyntaxException var5) {
                  src.sendFailure(Component.literal("This command must be run by a player."));
                  return 0;
               }

               int value = IntegerArgumentType.getInteger(ctx, "value");
               int finalValue = GorelickTrust.setTrust(p, value);
               src.sendSuccess(() -> Component.literal("Set Gorelick trust to " + finalValue + " (range -250 .. 1024)"), true);
               return 1;
            }))
      );
   }
}
