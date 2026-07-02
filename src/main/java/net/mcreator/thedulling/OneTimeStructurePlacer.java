package net.mcreator.thedulling;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.event.level.LevelEvent.Load;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class OneTimeStructurePlacer {
   private static final ResourceLocation NBT_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "sacreligious_fortress");
   private static final BlockPos TARGET_POS = new BlockPos(0, 0, 0);

   @SubscribeEvent
   public static void onLevelLoad(Load event) {
      if (event.getLevel() instanceof ServerLevel level) {
         if (level.dimension() == Level.OVERWORLD) {
            OneTimeStructureData data = OneTimeStructureData.get(level);
            if (!data.placed_sacreligious_altar) {
               StructureTemplate template = level.getStructureManager().getOrCreate(NBT_ID);
               if (template != null) {
                  StructurePlaceSettings settings = new StructurePlaceSettings();
                  template.placeInWorld(level, TARGET_POS, TARGET_POS, settings, level.getRandom(), 2);
                  data.placed_sacreligious_altar = true;
                  data.setDirty();
               }
            }
         }
      }
   }
}
