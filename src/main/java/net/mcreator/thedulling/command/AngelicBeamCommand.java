package net.mcreator.thedulling.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.mcreator.thedulling.AngelicBeamManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class AngelicBeamCommand {
   @SubscribeEvent
   public static void registerCommand(RegisterCommandsEvent event) {
      register(event.getDispatcher());
   }

   private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingangelicbeam").requires(source -> source.hasPermission(2)))
            .then(
               Commands.argument("pos", Vec3Argument.vec3())
                  .then(
                     Commands.argument("duration", IntegerArgumentType.integer(1))
                        .then(
                           Commands.argument("radius", FloatArgumentType.floatArg(0.05F))
                              .executes(
                                 context -> {
                                    CommandSourceStack source = (CommandSourceStack)context.getSource();
                                    ServerLevel level = source.getLevel();
                                    Vec3 pos = Vec3Argument.getVec3(context, "pos");
                                    int duration = IntegerArgumentType.getInteger(context, "duration");
                                    float radius = FloatArgumentType.getFloat(context, "radius");
                                    AngelicBeamManager.trigger(level, pos.x, pos.y, pos.z, duration, radius);
                                    source.sendSuccess(
                                       () -> Component.literal(
                                             "Triggered angelic beam at "
                                                + String.format("%.2f, %.2f, %.2f", pos.x, pos.y, pos.z)
                                                + " for "
                                                + duration
                                                + " ticks with radius "
                                                + radius
                                          ),
                                       true
                                    );
                                    return 1;
                                 }
                              )
                        )
                  )
            )
      );
   }
}
