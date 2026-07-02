package net.mcreator.thedulling.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.ThedullingMod;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   bus = Bus.FORGE
)
public class TestShakeCommand {
   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent e) {
      LiteralArgumentBuilder<CommandSourceStack> cmd = (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal("dullingtestshake")
            .requires(src -> src.hasPermission(0)))
         .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 30)).executes(ctx -> {
            int seconds = IntegerArgumentType.getInteger(ctx, "seconds");
            CommandSourceStack src = (CommandSourceStack)ctx.getSource();
            ServerPlayer player = src.getPlayerOrException();
            int ticks = seconds * 20;
            float intensity = 0.8F;
            ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(ticks, intensity));
            src.sendSuccess(() -> Component.literal("Shaking for " + seconds + "s (intensity " + intensity + ")"), true);
            return 1;
         }));
      e.getDispatcher().register(cmd);
   }
}
