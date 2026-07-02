package net.mcreator.thedulling.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.mcreator.thedulling.entity.TestBeamEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber
public class TestBeamCommand {
   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      register(event.getDispatcher());
   }

   private static void register(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingtestbeam").requires(src -> src.hasPermission(2)))
            .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 300)).executes(ctx -> {
               int seconds = IntegerArgumentType.getInteger(ctx, "seconds");
               CommandSourceStack src = (CommandSourceStack)ctx.getSource();
               if (src.getEntity() instanceof Player player) {
                  if (player.level() instanceof ServerLevel sl) {
                     TestBeamEntity beam = new TestBeamEntity((EntityType<?>)ThedullingModEntities.TEST_BEAM.get(), sl);
                     beam.init(player, seconds, 64.0F);
                     sl.addFreshEntity(beam);
                     return 1;
                  } else {
                     return 0;
                  }
               } else {
                  return 0;
               }
            }))
      );
   }
}
