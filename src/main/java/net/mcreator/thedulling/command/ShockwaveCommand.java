package net.mcreator.thedulling.command;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.mcreator.thedulling.ShockwaveManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ShockwaveCommand {
   @SubscribeEvent
   public static void register(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingshockwave").requires(source -> source.hasPermission(2)))
               .then(
                  ((RequiredArgumentBuilder)Commands.argument("pos", Vec3Argument.vec3())
                        .executes(ctx -> run((CommandSourceStack)ctx.getSource(), Vec3Argument.getVec3(ctx, "pos"), defaultSettings())))
                     .then(
                        ((RequiredArgumentBuilder)Commands.argument("max_radius", FloatArgumentType.floatArg(0.0F)).executes(ctx -> {
                              ShockwaveManager.Settings settings = defaultSettings().torusMaxRadius(FloatArgumentType.getFloat(ctx, "max_radius"));
                              return run((CommandSourceStack)ctx.getSource(), Vec3Argument.getVec3(ctx, "pos"), settings);
                           }))
                           .then(
                              ((RequiredArgumentBuilder)Commands.argument("thickness", FloatArgumentType.floatArg(0.1F))
                                    .executes(
                                       ctx -> {
                                          ShockwaveManager.Settings settings = defaultSettings()
                                             .torusMaxRadius(FloatArgumentType.getFloat(ctx, "max_radius"))
                                             .ringThickness(FloatArgumentType.getFloat(ctx, "thickness"));
                                          return run((CommandSourceStack)ctx.getSource(), Vec3Argument.getVec3(ctx, "pos"), settings);
                                       }
                                    ))
                                 .then(
                                    ((RequiredArgumentBuilder)Commands.argument("duration_ticks", FloatArgumentType.floatArg(1.0F))
                                          .executes(
                                             ctx -> {
                                                ShockwaveManager.Settings settings = defaultSettings()
                                                   .torusMaxRadius(FloatArgumentType.getFloat(ctx, "max_radius"))
                                                   .ringThickness(FloatArgumentType.getFloat(ctx, "thickness"))
                                                   .torusExpandTicks(Math.round(FloatArgumentType.getFloat(ctx, "duration_ticks")));
                                                return run((CommandSourceStack)ctx.getSource(), Vec3Argument.getVec3(ctx, "pos"), settings);
                                             }
                                          ))
                                       .then(
                                          ((RequiredArgumentBuilder)Commands.argument("damage", FloatArgumentType.floatArg(0.0F))
                                                .executes(
                                                   ctx -> {
                                                      ShockwaveManager.Settings settings = defaultSettings()
                                                         .torusMaxRadius(FloatArgumentType.getFloat(ctx, "max_radius"))
                                                         .ringThickness(FloatArgumentType.getFloat(ctx, "thickness"))
                                                         .torusExpandTicks(Math.round(FloatArgumentType.getFloat(ctx, "duration_ticks")))
                                                         .damage(FloatArgumentType.getFloat(ctx, "damage"));
                                                      return run((CommandSourceStack)ctx.getSource(), Vec3Argument.getVec3(ctx, "pos"), settings);
                                                   }
                                                ))
                                             .then(
                                                ((RequiredArgumentBuilder)Commands.argument("angle", FloatArgumentType.floatArg(-180.0F, 180.0F))
                                                      .executes(
                                                         ctx -> {
                                                            ShockwaveManager.Settings settings = defaultSettings()
                                                               .torusMaxRadius(FloatArgumentType.getFloat(ctx, "max_radius"))
                                                               .ringThickness(FloatArgumentType.getFloat(ctx, "thickness"))
                                                               .torusExpandTicks(Math.round(FloatArgumentType.getFloat(ctx, "duration_ticks")))
                                                               .damage(FloatArgumentType.getFloat(ctx, "damage"))
                                                               .angleDeg(FloatArgumentType.getFloat(ctx, "angle"));
                                                            return run((CommandSourceStack)ctx.getSource(), Vec3Argument.getVec3(ctx, "pos"), settings);
                                                         }
                                                      ))
                                                   .then(
                                                      Commands.argument("rotation", FloatArgumentType.floatArg(0.0F, 360.0F))
                                                         .executes(
                                                            ctx -> {
                                                               ShockwaveManager.Settings settings = defaultSettings()
                                                                  .torusMaxRadius(FloatArgumentType.getFloat(ctx, "max_radius"))
                                                                  .ringThickness(FloatArgumentType.getFloat(ctx, "thickness"))
                                                                  .torusExpandTicks(Math.round(FloatArgumentType.getFloat(ctx, "duration_ticks")))
                                                                  .damage(FloatArgumentType.getFloat(ctx, "damage"))
                                                                  .angleDeg(FloatArgumentType.getFloat(ctx, "angle"))
                                                                  .rotationDeg(FloatArgumentType.getFloat(ctx, "rotation"));
                                                               return run((CommandSourceStack)ctx.getSource(), Vec3Argument.getVec3(ctx, "pos"), settings);
                                                            }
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

   private static ShockwaveManager.Settings defaultSettings() {
      return new ShockwaveManager.Settings()
         .sphereMaxRadius(5.0F)
         .sphereExpandTicks(20)
         .sphereImplodeTicks(5)
         .torusMaxRadius(24.0F)
         .ringThickness(3.0F)
         .torusExpandTicks(80)
         .torusFadeTicks(10)
         .damage(20.0F)
         .horizontalKnockback(2.4F)
         .verticalKnockback(0.95F)
         .angleDeg(0.0F)
         .rotationDeg(0.0F);
   }

   private static int run(CommandSourceStack source, Vec3 pos, ShockwaveManager.Settings settings) {
      ShockwaveManager.start(source.getLevel(), pos, settings);
      source.sendSuccess(
         () -> Component.literal(
               "Scheduled shockwave at " + String.format("%.2f", pos.x) + ", " + String.format("%.2f", pos.y) + ", " + String.format("%.2f", pos.z)
            ),
         true
      );
      return 1;
   }
}
