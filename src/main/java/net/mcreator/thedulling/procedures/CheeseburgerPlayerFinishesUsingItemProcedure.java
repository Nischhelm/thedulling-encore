package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.ThedullingMod;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;

public class CheeseburgerPlayerFinishesUsingItemProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z) {
      ThedullingMod.queueServerWork(
         20,
         () -> {
            if (world instanceof Level _level) {
               if (!_level.isClientSide()) {
                  _level.playSound(
                     null,
                     BlockPos.containing(x, y, z),
                     (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "burrrrpp")),
                     SoundSource.MASTER,
                     1.0F,
                     1.0F
                  );
               } else {
                  _level.playLocalSound(
                     x,
                     y,
                     z,
                     (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "burrrrpp")),
                     SoundSource.MASTER,
                     1.0F,
                     1.0F,
                     false
                  );
               }
            }
         }
      );
   }
}
