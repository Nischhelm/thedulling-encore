package net.mcreator.thedullingmixin;

import java.util.List;
import net.mcreator.thedulling.RisingBlockCollisionHooks;
import net.mcreator.thedulling.RisingBlockEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Entity.class})
public abstract class EntityRisingBlockCollisionMixin {
   @Inject(
      method = {"collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$collideWithRisingBlocks(Vec3 movement, CallbackInfoReturnable<Vec3> cir) {
      Entity self = (Entity)(Object)this;
      Level level = self.level();
      if (level != null && movement != null) {
         if (!(self instanceof RisingBlockEntity)) {
            AABB currentBox = self.getBoundingBox();
            AABB movementBox = currentBox.expandTowards(movement);
            List<VoxelShape> vanillaEntityShapes = level.getEntityCollisions(self, movementBox);
            List<VoxelShape> mergedEntityShapes = RisingBlockCollisionHooks.appendRisingBlockCollisionShapes(level, self, movementBox, vanillaEntityShapes);
            if (mergedEntityShapes != vanillaEntityShapes) {
               Vec3 correctedMovement = Entity.collideBoundingBox(self, movement, currentBox, level, mergedEntityShapes);
               cir.setReturnValue(correctedMovement);
            }
         }
      }
   }
}
