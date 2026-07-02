package net.mcreator.thedullingmixin;

import java.util.List;
import net.mcreator.thedulling.RisingBlockCollisionHooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityGetter.class})
public abstract class EntityGetterRisingBlockCollisionMixin {
   @Inject(
      method = {"getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void thedulling$addRisingBlockCollisionShapes(Entity entity, AABB box, CallbackInfoReturnable<List<VoxelShape>> cir) {
      List<VoxelShape> original = (List<VoxelShape>)cir.getReturnValue();
      List<VoxelShape> merged = RisingBlockCollisionHooks.appendRisingBlockCollisionShapes((EntityGetter)this, entity, box, original);
      if (merged != original) {
         cir.setReturnValue(merged);
      }
   }
}
