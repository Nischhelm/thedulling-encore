package net.mcreator.thedullingmixin;

import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({AbstractArrow.class})
public interface AbstractArrowAccessor {
   @Accessor("inGroundTime")
   int thedulling$getInGroundTime();
}
