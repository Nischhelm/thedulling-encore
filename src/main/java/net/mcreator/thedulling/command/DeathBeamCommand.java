package net.mcreator.thedulling.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.mcreator.thedulling.world.DeathBeamManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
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
public class DeathBeamCommand {
   @SubscribeEvent
   public static void registerCommand(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingdeathbeam").requires(source -> source.hasPermission(2)))
               .then(
                  Commands.argument("duration", IntegerArgumentType.integer(1))
                     .then(
                        Commands.argument("thickness", DoubleArgumentType.doubleArg(0.05))
                           .then(
                              Commands.argument("damage", FloatArgumentType.floatArg(0.0F))
                                 .then(
                                    Commands.argument("range", DoubleArgumentType.doubleArg(0.5))
                                       .then(
                                          Commands.argument("tracking_speed", DoubleArgumentType.doubleArg(0.0))
                                             .then(
                                                Commands.argument("branches", IntegerArgumentType.integer(1))
                                                   .then(
                                                      ((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument(
                                                                     "attach", BoolArgumentType.bool()
                                                                  )
                                                                  .then(Commands.literal("look").executes(ctx -> executeLook(ctx))))
                                                               .then(
                                                                  Commands.literal("fixed")
                                                                     .then(
                                                                        Commands.argument("direction", Vec3Argument.vec3()).executes(ctx -> executeFixed(ctx))
                                                                     )
                                                               ))
                                                            .then(
                                                               Commands.literal("spin")
                                                                  .then(
                                                                     Commands.argument("axis", Vec3Argument.vec3())
                                                                        .then(
                                                                           Commands.argument("angle", DoubleArgumentType.doubleArg(0.0, 179.9))
                                                                              .executes(ctx -> executeSpin(ctx))
                                                                        )
                                                                  )
                                                            ))
                                                         .then(
                                                            Commands.literal("sweep")
                                                               .then(
                                                                  Commands.argument("axis", Vec3Argument.vec3())
                                                                     .then(
                                                                        Commands.argument("angle", DoubleArgumentType.doubleArg(0.0, 179.9))
                                                                           .executes(ctx -> executeSweep(ctx))
                                                                     )
                                                               )
                                                         )
                                                   )
                                             )
                                       )
                                 )
                           )
                     )
               )
         );
   }

   private static int executeLook(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
      DeathBeamManager.Settings settings = baseSettings(ctx, player);
      Vec3 initialOrigin = DeathBeamManager.playerEyeOrigin(player);
      Vec3 initialDirection = player.getViewVector(1.0F);
      boolean attach = BoolArgumentType.getBool(ctx, "attach");
      int branches = IntegerArgumentType.getInteger(ctx, "branches");
      Vec3 branchAxis = DeathBeamManager.safePerpendicular(initialDirection);
      settings.initialDirection(DeathBeamManager.DEFAULT_DOWN)
         .branchAxis(branches > 1 ? branchAxis : DeathBeamManager.WORLD_UP)
         .directionController(DeathBeamManager.trackPlayerCrosshair(player))
         .originController(attach ? DeathBeamManager.followPlayerEyes(player) : DeathBeamManager.fixedOrigin(initialOrigin));
      DeathBeamManager.start(player.serverLevel(), initialOrigin, settings);
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("DeathBeam scheduled: look"), true);
      return 1;
   }

   private static int executeFixed(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
      DeathBeamManager.Settings settings = baseSettings(ctx, player);
      Vec3 initialOrigin = DeathBeamManager.playerEyeOrigin(player);
      Vec3 direction = Vec3Argument.getVec3(ctx, "direction");
      boolean attach = BoolArgumentType.getBool(ctx, "attach");
      int branches = IntegerArgumentType.getInteger(ctx, "branches");
      Vec3 normalized = DeathBeamManager.normalizeOr(direction, DeathBeamManager.DEFAULT_DOWN);
      Vec3 branchAxis = DeathBeamManager.safePerpendicular(normalized);
      settings.initialDirection(normalized)
         .branchAxis(branches > 1 ? branchAxis : DeathBeamManager.WORLD_UP)
         .directionController(DeathBeamManager.fixedDirection(normalized))
         .originController(attach ? DeathBeamManager.followPlayerEyes(player) : DeathBeamManager.fixedOrigin(initialOrigin));
      DeathBeamManager.start(player.serverLevel(), initialOrigin, settings);
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("DeathBeam scheduled: fixed"), true);
      return 1;
   }

   private static int executeSpin(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
      DeathBeamManager.Settings settings = baseSettings(ctx, player);
      Vec3 initialOrigin = DeathBeamManager.playerEyeOrigin(player);
      Vec3 axis = Vec3Argument.getVec3(ctx, "axis");
      double angle = DoubleArgumentType.getDouble(ctx, "angle");
      double speed = DoubleArgumentType.getDouble(ctx, "tracking_speed");
      boolean attach = BoolArgumentType.getBool(ctx, "attach");
      int branches = IntegerArgumentType.getInteger(ctx, "branches");
      Vec3 normalizedAxis = DeathBeamManager.normalizeOr(axis, DeathBeamManager.WORLD_UP);
      Vec3 initialDirection = DeathBeamManager.directionAtAngleFromAxis(normalizedAxis, angle);
      settings.initialDirection(initialDirection)
         .branchAxis(branches > 1 ? normalizedAxis : DeathBeamManager.WORLD_UP)
         .directionController(DeathBeamManager.spinAroundAxis(normalizedAxis, angle, speed))
         .originController(attach ? DeathBeamManager.followPlayerEyes(player) : DeathBeamManager.fixedOrigin(initialOrigin));
      DeathBeamManager.start(player.serverLevel(), initialOrigin, settings);
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("DeathBeam scheduled: spin"), true);
      return 1;
   }

   private static int executeSweep(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
      DeathBeamManager.Settings settings = baseSettings(ctx, player);
      Vec3 initialOrigin = DeathBeamManager.playerEyeOrigin(player);
      Vec3 axis = Vec3Argument.getVec3(ctx, "axis");
      double angle = DoubleArgumentType.getDouble(ctx, "angle");
      double speed = DoubleArgumentType.getDouble(ctx, "tracking_speed");
      boolean attach = BoolArgumentType.getBool(ctx, "attach");
      int branches = IntegerArgumentType.getInteger(ctx, "branches");
      Vec3 normalizedAxis = DeathBeamManager.normalizeOr(axis, DeathBeamManager.WORLD_UP);
      Vec3 initialDirection = DeathBeamManager.sweepBaseDirection(normalizedAxis);
      settings.initialDirection(initialDirection)
         .branchAxis(branches > 1 ? normalizedAxis : DeathBeamManager.WORLD_UP)
         .directionController(DeathBeamManager.sweepAroundAxis(normalizedAxis, angle, speed))
         .originController(attach ? DeathBeamManager.followPlayerEyes(player) : DeathBeamManager.fixedOrigin(initialOrigin));
      DeathBeamManager.start(player.serverLevel(), initialOrigin, settings);
      ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("DeathBeam scheduled: sweep"), true);
      return 1;
   }

   private static DeathBeamManager.Settings baseSettings(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
      return new DeathBeamManager.Settings()
         .owner(player)
         .durationTicks(IntegerArgumentType.getInteger(ctx, "duration"))
         .introTicks(5)
         .fadeTicks(10)
         .beamThickness(DoubleArgumentType.getDouble(ctx, "thickness"))
         .damagePerPulse(FloatArgumentType.getFloat(ctx, "damage"))
         .maxRange(DoubleArgumentType.getDouble(ctx, "range"))
         .trackingSpeedDegPerTick(DoubleArgumentType.getDouble(ctx, "tracking_speed"))
         .branches(IntegerArgumentType.getInteger(ctx, "branches"));
   }
}
