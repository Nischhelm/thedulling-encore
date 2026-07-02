package net.mcreator.thedulling;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.mcreator.thedulling.world.DullingDarknessEvent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class DullingTestCommands {
   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingevent").requires(src -> src.hasPermission(2)))
            .then(Commands.literal("darkness").executes(ctx -> {
               ServerLevel overworld = ((CommandSourceStack)ctx.getSource()).getServer().getLevel(Level.OVERWORLD);
               if (overworld == null) {
                  ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("Overworld not available."));
                  return 0;
               } else {
                  DullingDarknessEvent.triggerNow(overworld);
                  ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("Triggered Dulling Darkness event."), true);
                  return 1;
               }
            }))
      );
   }
}
