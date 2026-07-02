package net.mcreator.thedullingmixin;

import java.util.Random;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({FishingHook.class})
public class FishingHookDullgelMixin {
   @Unique
   private static final ResourceLocation DULLGEL_FISHING_LOOT = ResourceLocation.fromNamespaceAndPath("thedulling", "gameplay/dullgel");
   @Unique
   private static final ResourceLocation VANILLA_FISHING_LOOT = ResourceLocation.fromNamespaceAndPath("minecraft", "gameplay/fishing");
   @Unique
   private static final String HEART_DIM_PATH = "heart_of_the_dulling";
   @Unique
   private boolean thedulling$didMobCatchThisRetrieve = false;
   @Unique
   private static final Random THE_DULLING_RNG = new Random();

   @Unique
   private static boolean thedulling$isInHeartDimension(Level level) {
      return level != null && "heart_of_the_dulling".equals(level.dimension().location().getPath());
   }

   @Unique
   private static boolean thedulling$canDullgelFish(FishingHook hook) {
      return hook != null && thedulling$isInHeartDimension(hook.level());
   }

   @Unique
   private static boolean thedulling$isDullgel(FluidState fs) {
      if (fs == null) {
         return false;
      } else {
         Fluid f = fs.getType();
         return f == ThedullingModFluids.DULLGEL.get() || f == ThedullingModFluids.FLOWING_DULLGEL.get();
      }
   }

   @Unique
   private static boolean thedulling$isBobberInDullgel(FishingHook hook) {
      if (hook == null) {
         return false;
      } else if (!thedulling$canDullgelFish(hook)) {
         return false;
      } else {
         Level level = hook.level();
         BlockPos p = BlockPos.containing(hook.getX(), hook.getY(), hook.getZ());
         return thedulling$isDullgel(level.getFluidState(p));
      }
   }

   @Unique
   private static ParticleOptions thedulling$eyeOrFallback(ParticleOptions fallback) {
      ParticleType<?> pt = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "eye"));
      return (ParticleOptions)(pt instanceof SimpleParticleType ? (SimpleParticleType)pt : fallback);
   }

   @Redirect(
      method = {"tick"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"
      ),
      require = 1
   )
   private boolean thedulling$fluidIsWaterInTick(FluidState state, TagKey<Fluid> tag) {
      if (tag == FluidTags.WATER && thedulling$isDullgel(state)) {
         Object ob = this;
         FishingHook self = (FishingHook)ob;
         return thedulling$canDullgelFish(self);
      } else {
         return state.is(tag);
      }
   }

   @Redirect(
      method = {"retrieve(Lnet/minecraft/world/item/ItemStack;)I"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"
      ),
      require = 0
   )
   private boolean thedulling$fluidIsWaterInRetrieve(FluidState state, TagKey<Fluid> tag) {
      if (tag == FluidTags.WATER && thedulling$isDullgel(state)) {
         FishingHook self = (FishingHook)(Object)this;
         return thedulling$canDullgelFish(self);
      } else {
         return state.is(tag);
      }
   }

   @Inject(
      method = {"retrieve(Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("HEAD")}
   )
   private void thedulling$resetMobCatchFlag(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      this.thedulling$didMobCatchThisRetrieve = false;
   }

   @Unique
   private void thedulling$spawnDullgelCatchMob(ServerLevel sl, FishingHook hook) {
      EntityType<?>[] types = new EntityType[]{
         ThedullingModEntities.DULLCOPTER.get(),
         ThedullingModEntities.REVEREND.get(),
         ThedullingModEntities.DULLGUNNER.get(),
         ThedullingModEntities.CURSEBRINGER.get(),
         ThedullingModEntities.GOSPELER.get(),
         ThedullingModEntities.HEXRINGER.get(),
         ThedullingModEntities.HARUSPEX.get()
      };
      int[] weights = new int[]{2, 2, 4, 2, 1, 2, 1};
      int total = 0;

      for (int w : weights) {
         total += Math.max(0, w);
      }

      if (total > 0) {
         int r = THE_DULLING_RNG.nextInt(total);
         int idx = 0;

         for (int i = 0; i < weights.length; i++) {
            r -= Math.max(0, weights[i]);
            if (r < 0) {
               idx = i;
               break;
            }
         }

         EntityType<?> type = types[idx];
         if (type != null) {
            Entity e = type.create(sl);
            if (e != null) {
               double x = hook.getX();
               double y = hook.getY();
               double z = hook.getZ();
               e.moveTo(x, y, z, THE_DULLING_RNG.nextFloat() * 360.0F, 0.0F);
               if (e instanceof Mob mob) {
                  mob.finalizeSpawn(sl, sl.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), MobSpawnType.EVENT, null, null);
               }

               sl.addFreshEntity(e);
            }
         }
      }
   }

   @ModifyArg(
      method = {"tick"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I"
      ),
      index = 0,
      require = 0
   )
   private ParticleOptions thedulling$swapServerParticles(ParticleOptions original) {
      Object ob = this;
      FishingHook self = (FishingHook)ob;
      if (!thedulling$isBobberInDullgel(self)) {
         return original;
      } else if (original == ParticleTypes.BUBBLE) {
         return thedulling$eyeOrFallback(original);
      } else {
         return original != ParticleTypes.SPLASH && original != ParticleTypes.FISHING ? original : ParticleTypes.MYCELIUM;
      }
   }

   @ModifyArg(
      method = {"tick"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"
      ),
      index = 0,
      require = 0
   )
   private ParticleOptions thedulling$swapClientParticles(ParticleOptions original) {
      Object ob = this;
      FishingHook self = (FishingHook)ob;
      if (!thedulling$isBobberInDullgel(self)) {
         return original;
      } else if (original == ParticleTypes.BUBBLE) {
         return thedulling$eyeOrFallback(original);
      } else {
         return (ParticleOptions)(original != ParticleTypes.SPLASH && original != ParticleTypes.FISHING ? original : ParticleTypes.MYCELIUM);
      }
   }

   @ModifyArg(
      method = {"catchingFish(Lnet/minecraft/core/BlockPos;)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I"
      ),
      index = 0,
      require = 0
   )
   private ParticleOptions thedulling$swapServerParticlesCatchingFish(ParticleOptions original) {
      Object ob = this;
      FishingHook self = (FishingHook)ob;
      if (!thedulling$isBobberInDullgel(self)) {
         return original;
      } else if (original == ParticleTypes.SPLASH || original == ParticleTypes.BUBBLE) {
         return thedulling$eyeOrFallback(original);
      } else {
         return (ParticleOptions)(original == ParticleTypes.FISHING ? ParticleTypes.MYCELIUM : original);
      }
   }

   @ModifyArg(
      method = {"catchingFish(Lnet/minecraft/core/BlockPos;)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"
      ),
      index = 0,
      require = 0
   )
   private ParticleOptions thedulling$swapClientParticlesCatchingFish(ParticleOptions original) {
      FishingHook self = (FishingHook)(Object)this;
      if (!thedulling$isBobberInDullgel(self)) {
         return original;
      } else if (original == ParticleTypes.SPLASH || original == ParticleTypes.BUBBLE) {
         return thedulling$eyeOrFallback(original);
      } else {
         return (ParticleOptions)(original == ParticleTypes.FISHING ? ParticleTypes.MYCELIUM : original);
      }
   }

   @ModifyArg(
      method = {"catchingFish(Lnet/minecraft/core/BlockPos;)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"
      ),
      index = 7,
      require = 0
   )
   private float thedulling$viscousBobberSplashPitch(float originalPitch) {
      FishingHook self = (FishingHook)(Object)this;
      return thedulling$isBobberInDullgel(self) ? 0.1F : originalPitch;
   }

   @ModifyArg(
      method = {"catchingFish(Lnet/minecraft/core/BlockPos;)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"
      ),
      index = 5,
      require = 0
   )
   private float thedulling$viscousBobberSplashPitchPos(float originalPitch) {
      FishingHook self = (FishingHook)(Object)this;
      return thedulling$isBobberInDullgel(self) ? 0.1F : originalPitch;
   }

   @ModifyArg(
      method = {"retrieve(Lnet/minecraft/world/item/ItemStack;)I"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/storage/loot/LootDataManager;getLootTable(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/world/level/storage/loot/LootTable;"
      ),
      index = 0,
      require = 0
   )
   private ResourceLocation thedulling$swapLootTable(ResourceLocation original) {
      FishingHook self = (FishingHook)(Object)this;
      if (!thedulling$isBobberInDullgel(self)) {
         return original;
      } else if (original == null || !original.equals(VANILLA_FISHING_LOOT)) {
         return original;
      } else if (!this.thedulling$didMobCatchThisRetrieve && THE_DULLING_RNG.nextInt(8) == 0) {
         this.thedulling$didMobCatchThisRetrieve = true;
         if (self.level() instanceof ServerLevel sl) {
            this.thedulling$spawnDullgelCatchMob(sl, self);
         }

         return BuiltInLootTables.EMPTY;
      } else {
         return DULLGEL_FISHING_LOOT;
      }
   }
}
