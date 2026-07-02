package net.mcreator.thedullingmixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;

@Mixin({Entity.class})
public abstract class EntityMoveProfilerMixin {
   private long thedulling$moveStartNanos;
   private Vec3 thedulling$moveVec;
   private AABB thedulling$boxBefore;

   @Inject(
      method = {"move"},
      at = {@At("HEAD")}
   )
   private void thedulling$moveStart(MoverType type, Vec3 movement, CallbackInfo ci) {
      Object ob = this;
      this.thedulling$moveStartNanos = System.nanoTime();
      this.thedulling$moveVec = movement;
      this.thedulling$boxBefore = ((Entity)ob).getBoundingBox();
   }

   @Inject(
      method = {"move"},
      at = {@At("RETURN")}
   )
   private void thedulling$moveEnd(MoverType type, Vec3 movement, CallbackInfo ci) {
      Object ob = this;
      long elapsedMs = (System.nanoTime() - this.thedulling$moveStartNanos) / 1000000L;
      if (elapsedMs >= 100L) {
         Entity e = (Entity)ob;
         ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
         AABB before = this.thedulling$boxBefore;
         AABB after = e.getBoundingBox();
         Vec3 vec = this.thedulling$moveVec;
         System.err
            .println(
               "[TheDulling MoveProfiler] Slow Entity.move: "
                  + elapsedMs
                  + " ms type="
                  + id
                  + " uuid="
                  + e.getUUID()
                  + " id="
                  + e.getId()
                  + " mover="
                  + type
                  + " pos=("
                  + fmt(e.getX())
                  + ", "
                  + fmt(e.getY())
                  + ", "
                  + fmt(e.getZ())
                  + ") movement=("
                  + fmt(vec.x)
                  + ", "
                  + fmt(vec.y)
                  + ", "
                  + fmt(vec.z)
                  + ") boxBefore="
                  + before
                  + " boxAfter="
                  + after
                  + " boxSizeBefore=("
                  + fmt(before.getXsize())
                  + ", "
                  + fmt(before.getYsize())
                  + ", "
                  + fmt(before.getZsize())
                  + ") boxSizeAfter=("
                  + fmt(after.getXsize())
                  + ", "
                  + fmt(after.getYsize())
                  + ", "
                  + fmt(after.getZsize())
                  + ")"
            );
      }
   }

   private static String fmt(double d) {
      return String.format(Locale.ROOT, "%.3f", d);
   }
}
