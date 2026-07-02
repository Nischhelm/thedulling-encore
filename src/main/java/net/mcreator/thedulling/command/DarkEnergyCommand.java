package net.mcreator.thedulling.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.mcreator.thedulling.world.DarkEnergyAttackManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DarkEnergyCommand {
   @SubscribeEvent
   public static void registerCommand(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingdarkenergy").requires(source -> source.hasPermission(2)))
               .then(Commands.argument("attach", BoolArgumentType.bool()).executes(ctx -> execute(ctx)))
         );
   }

   private static int execute(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
      boolean attach = BoolArgumentType.getBool(ctx, "attach");
      Vec3 initialOrigin = DarkEnergyAttackManager.playerEyeOrigin(player);
      DarkEnergyAttackManager.Settings settings = new DarkEnergyAttackManager.Settings()
         .owner(player)
         .introTicks(10)
         .firingTicks(15)
         .outroTicks(10)
         .projectileCount(3)
         .projectileIntervalTicks(5)
         .sphereRadius(1.5)
         .projectileSpeed(1.0)
         .targetController(DarkEnergyAttackManager.trackPlayerCrosshair(player, 96.0))
         .originController(attach ? DarkEnergyAttackManager.followPlayerEyes(player) : DarkEnergyAttackManager.fixedOrigin(initialOrigin));
      DarkEnergyAttackManager.start(player.serverLevel(), initialOrigin, settings);
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("DarkEnergy scheduled"), true);
      return 1;
   }
}
