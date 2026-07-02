package net.mcreator.thedullingmixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({SpawnEggItem.class})
public abstract class SpawnEggItemMixin {
   @Shadow
   @Final
   private int backgroundColor;
   @Shadow
   @Final
   private int highlightColor;

   @Inject(
      method = {"getColor"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$neutralizeCustomEggTint(int tintIndex, CallbackInfoReturnable<Integer> cir) {
      Object ob = this;
      Item self = (Item)ob;
      ResourceLocation id = ForgeRegistries.ITEMS.getKey(self);
      if (id != null) {
         if ("thedulling".equals(id.getNamespace())) {
            if (id.getPath().endsWith("_spawn_egg")) {
               if (this.backgroundColor != -1 || this.highlightColor != -1) {
                  cir.setReturnValue(-1);
               }
            }
         }
      }
   }
}
