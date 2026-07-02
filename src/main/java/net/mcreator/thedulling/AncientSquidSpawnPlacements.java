package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.AncientSquidEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD
)
public class AncientSquidSpawnPlacements {
   @SubscribeEvent
   public static void registerSpawnPlacements(SpawnPlacementRegisterEvent event) {
      event.register(
         (EntityType)ThedullingModEntities.ANCIENT_SQUID.get(),
         Type.NO_RESTRICTIONS,
         Types.MOTION_BLOCKING_NO_LEAVES,
         AncientSquidEntity::canSpawn,
         Operation.REPLACE
      );
   }
}
