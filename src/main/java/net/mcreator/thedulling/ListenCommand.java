package net.mcreator.thedulling;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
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
public final class ListenCommand {
   private ListenCommand() {
   }

   @SubscribeEvent
   public static void registerCommand(RegisterCommandsEvent event) {
      register(event.getDispatcher());
   }

   private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullinglisten").requires(source -> source.hasPermission(0)))
            .executes(ctx -> execute((CommandSourceStack)ctx.getSource()))
      );
   }

   private static int execute(CommandSourceStack source) {
      try {
         ServerPlayer player = source.getPlayerOrException();
         boolean oldValue = BrainObserver.canSeeBrain(player);
         boolean newValue = !oldValue;
         BrainObserver.setCanSeeBrain(player, newValue);
         if (newValue) {
            player.displayClientMessage(Component.literal("You can hear the Dulling's observations of your world."), false);
         } else {
            player.displayClientMessage(Component.literal("You are no longer eavesdropping."), false);
         }

         return 1;
      } catch (Exception var4) {
         source.sendFailure(Component.literal("Only a player can use this command."));
         return 0;
      }
   }
}
