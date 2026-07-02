package net.mcreator.thedulling;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.mcreator.thedulling.world.DullingPointsData;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class DullingPointsCommand {
   private DullingPointsCommand() {
   }

   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingpoints")
                        .requires(source -> source.hasPermission(2)))
                     .then(
                        Commands.literal("get")
                           .then(
                              Commands.argument("dimension", ResourceLocationArgument.id())
                                 .executes(
                                    ctx -> {
                                       CommandSourceStack source = (CommandSourceStack)ctx.getSource();
                                       ResourceLocation dimId = ResourceLocationArgument.getId(ctx, "dimension");
                                       ServerLevel level = resolveDimension(source, dimId);
                                       if (level == null) {
                                          source.sendFailure(Component.literal("Dimension is not loaded or does not exist: " + dimId));
                                          return 0;
                                       } else if (!DullingWorldData.usesChunkSystem(level)) {
                                          source.sendFailure(Component.literal("Dimension does not use Dulling Points: " + dimId));
                                          return 0;
                                       } else {
                                          int points = DullingPointsData.get(level).getPoints(level);
                                          source.sendSuccess(
                                             () -> Component.literal("Dulling Points in ")
                                                   .append(Component.literal(dimId.toString()).withStyle(ChatFormatting.AQUA))
                                                   .append(Component.literal(": "))
                                                   .append(Component.literal(String.valueOf(points)).withStyle(ChatFormatting.GOLD)),
                                             false
                                          );
                                          return 1;
                                       }
                                    }
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("add")
                        .then(
                           Commands.argument("amount", IntegerArgumentType.integer(0))
                              .then(
                                 Commands.argument("dimension", ResourceLocationArgument.id())
                                    .executes(
                                       ctx -> {
                                          CommandSourceStack source = (CommandSourceStack)ctx.getSource();
                                          int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                          ResourceLocation dimId = ResourceLocationArgument.getId(ctx, "dimension");
                                          ServerLevel level = resolveDimension(source, dimId);
                                          if (level == null) {
                                             source.sendFailure(Component.literal("Dimension is not loaded or does not exist: " + dimId));
                                             return 0;
                                          } else if (!DullingWorldData.usesChunkSystem(level)) {
                                             source.sendFailure(Component.literal("Dimension does not use Dulling Points: " + dimId));
                                             return 0;
                                          } else {
                                             DullingPointsData data = DullingPointsData.get(level);
                                             int before = data.getPoints(level);
                                             int after = data.addPoints(level, amount);
                                             DullingWorldData.get(level).getInfectionTier(level);
                                             source.sendSuccess(
                                                () -> Component.literal("Added ")
                                                      .append(Component.literal(String.valueOf(amount)).withStyle(ChatFormatting.GREEN))
                                                      .append(Component.literal(" Dulling Points to "))
                                                      .append(Component.literal(dimId.toString()).withStyle(ChatFormatting.AQUA))
                                                      .append(Component.literal(". "))
                                                      .append(Component.literal(before + " -> " + after).withStyle(ChatFormatting.GOLD)),
                                                true
                                             );
                                             return 1;
                                          }
                                       }
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("remove")
                     .then(
                        Commands.argument("amount", IntegerArgumentType.integer(0))
                           .then(
                              Commands.argument("dimension", ResourceLocationArgument.id())
                                 .executes(
                                    ctx -> {
                                       CommandSourceStack source = (CommandSourceStack)ctx.getSource();
                                       int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                       ResourceLocation dimId = ResourceLocationArgument.getId(ctx, "dimension");
                                       ServerLevel level = resolveDimension(source, dimId);
                                       if (level == null) {
                                          source.sendFailure(Component.literal("Dimension is not loaded or does not exist: " + dimId));
                                          return 0;
                                       } else if (!DullingWorldData.usesChunkSystem(level)) {
                                          source.sendFailure(Component.literal("Dimension does not use Dulling Points: " + dimId));
                                          return 0;
                                       } else {
                                          DullingPointsData data = DullingPointsData.get(level);
                                          int before = data.getPoints(level);
                                          int after = data.removePoints(level, amount);
                                          DullingWorldData.get(level).getInfectionTier(level);
                                          source.sendSuccess(
                                             () -> Component.literal("Removed ")
                                                   .append(Component.literal(String.valueOf(amount)).withStyle(ChatFormatting.RED))
                                                   .append(Component.literal(" Dulling Points from "))
                                                   .append(Component.literal(dimId.toString()).withStyle(ChatFormatting.AQUA))
                                                   .append(Component.literal(". "))
                                                   .append(Component.literal(before + " -> " + after).withStyle(ChatFormatting.GOLD)),
                                             true
                                          );
                                          return 1;
                                       }
                                    }
                                 )
                           )
                     )
               )
         );
   }

   private static ServerLevel resolveDimension(CommandSourceStack source, ResourceLocation dimId) {
      if (source != null && source.getServer() != null && dimId != null) {
         ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, dimId);
         return source.getServer().getLevel(key);
      } else {
         return null;
      }
   }
}
