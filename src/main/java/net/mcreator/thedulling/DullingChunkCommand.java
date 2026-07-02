package net.mcreator.thedulling;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class DullingChunkCommand {
   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingchunkinfo").requires(source -> source.hasPermission(2)))
               .executes(ctx -> {
                  CommandSourceStack source = (CommandSourceStack)ctx.getSource();

                  for (Component msg : DullingInfoMessageBuilder.buildMessages(source.getServer())) {
                     source.sendSuccess(() -> msg, false);
                  }

                  return 1;
               })
         );
   }
}
