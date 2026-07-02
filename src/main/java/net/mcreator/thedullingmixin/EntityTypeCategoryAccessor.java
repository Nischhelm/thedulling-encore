package net.mcreator.thedullingmixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({EntityType.class})
public interface EntityTypeCategoryAccessor {
   @Accessor("category")
   @Mutable
   void thedulling$setCategory(MobCategory var1);
}
