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
public final class DullingLogsCommand {
   private static volatile boolean enabled = false;

   private DullingLogsCommand() {
   }

   public static boolean logsEnabled() {
      return enabled;
   }

   private static void setLogsEnabled(boolean value) {
      enabled = value;
   }

   @SubscribeEvent
   public static void register(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullinglogs")
                     .requires(source -> source.hasPermission(0)))
                  .then(Commands.literal("on").executes(ctx -> {
                     setLogsEnabled(true);
                     ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("[TheDulling] Profiler/watchdog logs enabled."), false);
                     return 1;
                  })))
               .then(Commands.literal("off").executes(ctx -> {
                  setLogsEnabled(false);
                  ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("[TheDulling] Profiler/watchdog logs disabled."), false);
                  return 1;
               }))
         );
   }
}
