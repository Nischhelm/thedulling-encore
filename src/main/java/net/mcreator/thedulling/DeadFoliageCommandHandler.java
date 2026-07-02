package net.mcreator.thedulling;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DeadFoliageCommandHandler {
   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingtoggledeadfoliage").requires(src -> src.hasPermission(2)))
               .executes(ctx -> {
                  boolean newState = DeadFoliageState.toggle();
                  ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("Dead foliage mode: " + (newState ? "ON" : "OFF")), true);
                  return 1;
               })
         );
   }
}
