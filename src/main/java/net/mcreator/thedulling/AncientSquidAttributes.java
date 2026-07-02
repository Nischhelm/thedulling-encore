package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.ActiveSecurityBlockEntity;
import net.mcreator.thedulling.entity.AncientSquidEntity;
import net.mcreator.thedulling.entity.BurgeoningSporeEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD
)
public class AncientSquidAttributes {
   @SubscribeEvent
   public static void registerAttributes(EntityAttributeCreationEvent event) {
      event.put((EntityType)ThedullingModEntities.ANCIENT_SQUID.get(), AncientSquidEntity.createAttributes().build());
      event.put((EntityType)ThedullingModEntities.ACTIVE_SECURITY_BLOCK.get(), ActiveSecurityBlockEntity.createAttributes().build());
      event.put((EntityType)ThedullingModEntities.BURGEONING_SPORE.get(), BurgeoningSporeEntity.createAttributes().build());
   }
}
