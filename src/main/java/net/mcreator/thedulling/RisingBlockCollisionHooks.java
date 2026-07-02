package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class RisingBlockCollisionHooks {
   private static final double SEARCH_EPSILON = 1.0E-4;

   private RisingBlockCollisionHooks() {
   }

   public static List<VoxelShape> appendRisingBlockCollisionShapes(
      EntityGetter entityGetter, Entity movingEntity, AABB movingBox, List<VoxelShape> originalShapes
   ) {
      if (entityGetter == null || movingBox == null) {
         return originalShapes;
      } else if (movingEntity instanceof RisingBlockEntity) {
         return originalShapes;
      } else if (movingEntity != null && movingEntity.isSpectator()) {
         return originalShapes;
      } else {
         AABB searchBox = movingBox.inflate(1.0E-4);
         List<RisingBlockEntity> risingBlocks = entityGetter.getEntitiesOfClass(
            RisingBlockEntity.class,
            searchBox,
            blockx -> blockx != null
                  && !blockx.isRemoved()
                  && blockx.hasValidCarriedBlock()
                  && blockx.canRisingBlockCollideWith(movingEntity)
                  && blockx.getRisingCollisionBox().intersects(searchBox)
         );
         if (risingBlocks.isEmpty()) {
            return originalShapes;
         } else {
            List<VoxelShape> merged = new ArrayList<>(originalShapes.size() + risingBlocks.size());
            merged.addAll(originalShapes);

            for (RisingBlockEntity block : risingBlocks) {
               merged.add(Shapes.create(block.getRisingCollisionBox()));
            }

            return merged;
         }
      }
   }
}
