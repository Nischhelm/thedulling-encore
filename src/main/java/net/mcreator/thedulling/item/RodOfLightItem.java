package net.mcreator.thedulling.item;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

public class RodOfLightItem extends Item {
   private static final int COOLDOWN_TICKS = 30;
   private static final double MAX_RANGE = 24.0;
   private static final float DAMAGE = 4.0F;
   private static final double PARTICLE_STEP = 0.25;
   private static final String[] HORROR_KEYWORDS = new String[]{
      "dweller",
      "from_the_caves",
      "fromthecaves",
      "from-the-caves",
      "man",
      "from_the_fog",
      "fromthefog",
      "from-the-fog",
      "herobrine",
      "broken_script",
      "brokenscript",
      "broken-script",
      "no_moon",
      "nomoon",
      "no-moon",
      "nomoon.jar",
      "jar",
      "moon",
      "void",
      "anomaly",
      "anomalies",
      "corrupt",
      "stalker",
      "hunter",
      "hell"
   };

   public RodOfLightItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(stack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_light.description_0"));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.pass(stack);
      } else {
         Vec3 eye = player.getEyePosition();
         Vec3 look = player.getLookAngle();
         Vec3 end = eye.add(look.scale(24.0));
         BlockHitResult blockHit = level.clip(new ClipContext(eye, end, Block.COLLIDER, Fluid.NONE, player));
         double blockDist2 = blockHit.getType() == Type.MISS ? Double.POSITIVE_INFINITY : blockHit.getLocation().distanceToSqr(eye);
         EntityHitResult entityHit = findEntityHit(level, player, eye, end, e -> e.isPickable() && e != player);
         double entityDist2 = entityHit == null ? Double.POSITIVE_INFINITY : entityHit.getLocation().distanceToSqr(eye);
         Vec3 impactPoint;
         boolean hitEntity;
         if (entityDist2 < blockDist2) {
            impactPoint = entityHit.getLocation();
            hitEntity = true;
         } else if (blockHit.getType() != Type.MISS) {
            impactPoint = blockHit.getLocation();
            hitEntity = false;
         } else {
            impactPoint = end;
            hitEntity = false;
         }

         player.getCooldowns().addCooldown(this, 30);
         spawnBeamParticles(level, eye, impactPoint);
         if (!level.isClientSide) {
            ServerLevel s = (ServerLevel)level;
            if (hitEntity && entityHit != null && entityHit.getEntity() != null) {
               Entity target = entityHit.getEntity();
               if (isHorrorDwellerEntity(target)) {
                  SoundEvent bell = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft","block.bell.use"));
                  if (bell != null) {
                     s.playSound(null, target.blockPosition(), bell, SoundSource.PLAYERS, 1.0F, 1.0F);
                  }

                  player.displayClientMessage(Component.literal("The dwellers in darkness shall be cast out."), false);
                  forceBypassSmite(s, target);
               } else {
                  DamageSource src = s.damageSources().magic();
                  target.hurt(src, 4.0F);
               }
            } else if (blockHit.getType() != Type.MISS) {
               handleBlockInteraction(s, blockHit);
            }
         }

         player.gameEvent(GameEvent.ITEM_INTERACT_FINISH);
         player.swing(hand);
         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
      }
   }

   private static void spawnBeamParticles(Level level, Vec3 start, Vec3 end) {
      Vec3 dir = end.subtract(start);
      double len = dir.length();
      if (!(len <= 1.0E-6)) {
         Vec3 step = dir.scale(1.0 / len * 0.25);
         int count = Mth.floor(len / 0.25);

         for (int i = 0; i <= count; i++) {
            Vec3 p = start.add(step.scale((double)i));
            if (level instanceof ServerLevel s) {
               s.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            } else {
               level.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0.0, 0.0, 0.0);
            }
         }
      }
   }

   @Nullable
   private static EntityHitResult findEntityHit(Level level, Entity shooter, Vec3 start, Vec3 end, Predicate<Entity> predicate) {
      AABB aabb = new AABB(start, end).inflate(1.0);
      return ProjectileUtil.getEntityHitResult(level, shooter, start, end, aabb, predicate);
   }

   private static void handleBlockInteraction(ServerLevel level, BlockHitResult hit) {
      BlockPos pos = hit.getBlockPos();
      Direction face = hit.getDirection();
      BlockState state = level.getBlockState(pos);
      if (state.getBlock() instanceof CampfireBlock) {
         boolean hasLit = state.hasProperty(CampfireBlock.LIT);
         boolean isLit = hasLit && (Boolean)state.getValue(CampfireBlock.LIT);
         boolean waterlogged = state.hasProperty(CampfireBlock.WATERLOGGED) && (Boolean)state.getValue(CampfireBlock.WATERLOGGED);
         if (hasLit && !isLit && !waterlogged) {
            level.setBlock(pos, (BlockState)state.setValue(CampfireBlock.LIT, true), 11);
            level.levelEvent(null, 1009, pos, 0);
            level.gameEvent(null, GameEvent.BLOCK_CHANGE, pos);
            return;
         }
      }

      BlockPos firePos = pos.relative(face);
      if (level.isEmptyBlock(firePos) && state.isFlammable(level, pos, face)) {
         level.setBlock(firePos, Blocks.FIRE.defaultBlockState(), 11);
         level.gameEvent(null, GameEvent.BLOCK_PLACE, firePos);
      } else {
         if (face == Direction.UP && level.isEmptyBlock(pos.above()) && state.isFlammable(level, pos, Direction.UP)) {
            level.setBlock(pos.above(), Blocks.FIRE.defaultBlockState(), 11);
            level.gameEvent(null, GameEvent.BLOCK_PLACE, pos.above());
         }
      }
   }

   private static boolean isHorrorDwellerEntity(Entity target) {
      ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
      if (id == null) {
         return false;
      } else {
         String ns = id.getNamespace().toLowerCase(Locale.ROOT);
         String modName = ModList.get().getModContainerById(ns).map(c -> c.getModInfo().getDisplayName().toLowerCase(Locale.ROOT)).orElse("");

         for (String key : HORROR_KEYWORDS) {
            String k = key.toLowerCase(Locale.ROOT);
            if (ns.contains(k) || modName.contains(k)) {
               return true;
            }
         }

         return false;
      }
   }

   private static void forceBypassSmite(ServerLevel level, Entity target) {
      try {
         if (target instanceof LivingEntity le) {
            le.setHealth(0.0F);
            le.hurt(level.damageSources().fellOutOfWorld(), 1000000.0F);
            if (le.isAlive()) {
               le.remove(RemovalReason.KILLED);
               if (!le.isRemoved() && le.isAlive()) {
                  le.discard();
               }
            }
         } else {
            target.discard();
         }
      } catch (Throwable var5) {
         try {
            target.discard();
         } catch (Throwable var4) {
         }
      }
   }
}
