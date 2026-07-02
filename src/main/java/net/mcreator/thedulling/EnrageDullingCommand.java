package net.mcreator.thedulling;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class EnrageDullingCommand {
   @SubscribeEvent
   public static void registerCommand(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dulling_enrage").requires(source -> source.hasPermission(2))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            AABB box = player.getBoundingBox().inflate(16.0);
            List<Entity> entities = player.level().getEntities(player, box, entityx -> entityx instanceof LivingEntity);
            int count = 0;

            for (Entity entity : entities) {
               if (entity instanceof LivingEntity) {
                  LivingEntity living = (LivingEntity)entity;
                  if (living.getAttribute((Attribute)ThedullingModAttributes.DULL.get()) != null) {
                     EnragementManager.start(living);
                     count++;
                  }
               }
            }

            int finalCount = count;
            ((CommandSourceStack)context.getSource())
               .sendSuccess(() -> Component.literal("Enraged " + finalCount + " Dulling entities within 16 blocks."), true);
            return finalCount;
         })
      );
   }
}
