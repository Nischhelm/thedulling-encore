package net.mcreator.thedulling;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.mcreator.thedulling.base.BaseLocator;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class DullingBaseCommand {
   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingbase")
                        .requires(src -> src.hasPermission(2)))
                     .then(
                        Commands.literal("locate")
                           .then(
                              Commands.argument("player", EntityArgument.player())
                                 .executes(ctx -> locate((CommandSourceStack)ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))
                           )
                     ))
                  .then(
                     Commands.literal("outline")
                        .then(
                           ((RequiredArgumentBuilder)Commands.argument("player", EntityArgument.player())
                                 .executes(ctx -> outline((CommandSourceStack)ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), 16)))
                              .then(
                                 Commands.argument("radius", IntegerArgumentType.integer(4, 64))
                                    .executes(
                                       ctx -> outline(
                                             (CommandSourceStack)ctx.getSource(),
                                             EntityArgument.getPlayer(ctx, "player"),
                                             IntegerArgumentType.getInteger(ctx, "radius")
                                          )
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("recalc")
                     .then(
                        Commands.argument("player", EntityArgument.player())
                           .executes(ctx -> recalc((CommandSourceStack)ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))
                     )
               )
         );
   }

   private static int locate(CommandSourceStack src, ServerPlayer target) {
      ServerLevel level = src.getLevel();
      BlockPos base = BaseLocator.getBaseCenter(level, target.getUUID());
      if (base == null) {
         src.sendFailure(Component.literal("No inferred base for " + target.getGameProfile().getName() + " yet.").withStyle(ChatFormatting.RED));
         return 0;
      } else {
         src.sendSuccess(
            () -> Component.literal("Base for ")
                  .append(Component.literal(target.getGameProfile().getName()).withStyle(ChatFormatting.AQUA))
                  .append(Component.literal(" → "))
                  .append(Component.literal(base.getX() + " " + base.getY() + " " + base.getZ()).withStyle(ChatFormatting.GOLD))
                  .append(Component.literal(" in "))
                  .append(Component.literal(level.dimension().location().toString()).withStyle(ChatFormatting.GRAY)),
            false
         );
         return 1;
      }
   }

   private static int outline(CommandSourceStack src, ServerPlayer target, int radius) {
      ServerLevel level = src.getLevel();
      BlockPos center = BaseLocator.getBaseCenter(level, target.getUUID());
      if (center == null) {
         src.sendFailure(Component.literal("No inferred base to outline for " + target.getGameProfile().getName() + ".").withStyle(ChatFormatting.RED));
         return 0;
      } else {
         int r = Mth.clamp(radius, 4, 64);
         int y = center.getY();
         int x0 = center.getX() - r;
         int x1 = center.getX() + r;
         int z0 = center.getZ() - r;
         int z1 = center.getZ() + r;

         for (int x = x0; x <= x1; x++) {
            level.sendParticles(ParticleTypes.END_ROD, (double)x + 0.5, (double)y + 0.1, (double)z0 + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(ParticleTypes.END_ROD, (double)x + 0.5, (double)y + 0.1, (double)z1 + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
         }

         for (int z = z0; z <= z1; z++) {
            level.sendParticles(ParticleTypes.END_ROD, (double)x0 + 0.5, (double)y + 0.1, (double)z + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(ParticleTypes.END_ROD, (double)x1 + 0.5, (double)y + 0.1, (double)z + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
         }

         src.sendSuccess(
            () -> Component.literal("Outlined base for ")
                  .append(Component.literal(target.getGameProfile().getName()).withStyle(ChatFormatting.AQUA))
                  .append(Component.literal(" at "))
                  .append(Component.literal(center.getX() + " " + center.getY() + " " + center.getZ()).withStyle(ChatFormatting.GOLD))
                  .append(Component.literal(" (r=" + r + ")")),
            false
         );
         return 1;
      }
   }

   private static int recalc(CommandSourceStack src, ServerPlayer target) {
      ServerLevel level = src.getLevel();
      BaseLocator.recomputeAndStoreBase(level, target.getUUID());
      BlockPos base = BaseLocator.getBaseCenter(level, target.getUUID());
      if (base == null) {
         src.sendFailure(
            Component.literal("Recalculated, but still no strong base signal for " + target.getGameProfile().getName() + ".").withStyle(ChatFormatting.YELLOW)
         );
         return 0;
      } else {
         src.sendSuccess(
            () -> Component.literal("Recalculated base for ")
                  .append(Component.literal(target.getGameProfile().getName()).withStyle(ChatFormatting.AQUA))
                  .append(Component.literal(" → "))
                  .append(Component.literal(base.getX() + " " + base.getY() + " " + base.getZ()).withStyle(ChatFormatting.GOLD)),
            false
         );
         return 1;
      }
   }
}
