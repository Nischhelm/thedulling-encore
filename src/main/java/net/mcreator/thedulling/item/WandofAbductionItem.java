package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.ThedullingMod;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber
public class WandofAbductionItem extends Item {
   private static final String HELD_UUID_KEY = "thedulling_wand_hold_uuid";
   private static final String LAST_DRAIN_TICK_KEY = "thedulling_wand_last_drain";
   private static final String HOLD_DIST_KEY = "thedulling_wand_hold_dist";
   private static final String HELD_WAS_NOAI = "thedulling_wand_held_was_noai";
   private static final int DRAIN_INTERVAL_TICKS = 30;
   private static final double GRAB_RANGE = 16.0;
   private static final double HOLD_DIST_DEFAULT = 3.5;
   private static final double HOLD_DIST_MIN = 1.5;
   private static final double HOLD_DIST_MAX = 12.0;
   private static final double HOLD_HEIGHT = 0.5;
   private static final double RAY_FUZZ = 2.0;
   private static final double MAX_AABB_VOLUME = 27.0;
   private static final double LOS_PAD = 0.1;
   private static final int MANA_DRAIN_INTERVAL_TICKS = 20;
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("b9a3c3d6-4f44-4b3e-8f53-8c3ad8a9d1b2");
   private static final AttributeModifier MANA_COST_MODIFIER = new AttributeModifier(MANA_COST_MODIFIER_UUID, "Wand mana cost", 1.0, Operation.ADDITION);
   private static final UUID SPEED_MOD_UUID = UUID.fromString("4e1b2e7f-5d77-44b7-9b93-1c8a7f6b9a21");
   private static final AttributeModifier SPEED_MOD = new AttributeModifier(SPEED_MOD_UUID, "Wand use speed cancel", 4.0, Operation.MULTIPLY_TOTAL);

   public WandofAbductionItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.EPIC).durability(384));
   }

   @OnlyIn(Dist.CLIENT)
   public boolean isFoil(ItemStack stack) {
      return true;
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(stack, level, list, flag);
      list.add(Component.translatable("item.thedulling.wand_of_abduction.description_0"));
      list.add(Component.literal(String.format("Hold distance: %.1f m (scroll to adjust)", getHoldDist(stack))));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      player.startUsingItem(hand);
      return InteractionResultHolder.consume(stack);
   }

   public int getUseDuration(ItemStack stack) {
      return 72000;
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.NONE;
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put((Attribute)ThedullingModAttributes.MANA_COST.get(), MANA_COST_MODIFIER);
      }

      return builder.build();
   }

   public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remainingUseDuration) {
      if (level.isClientSide) {
         if (user instanceof Player p) {
            applySpeedCancelClient(p);
         }
      } else if (user instanceof ServerPlayer player) {
         ServerLevel server = player.serverLevel();
         if (stack.getDamageValue() >= stack.getMaxDamage()) {
            player.releaseUsingItem();
         } else {
            LivingEntity held = this.getHeldEntity(server, stack);
            if (held == null || !held.isAlive()) {
               held = this.findEntityToGrab(server, player);
               if (held != null) {
                  this.setHeldEntity(stack, held);
                  held.setNoGravity(true);
                  held.fallDistance = 0.0F;
                  if (held instanceof Mob m) {
                     stack.getOrCreateTag().putBoolean("thedulling_wand_held_was_noai", m.isNoAi());
                     m.setNoAi(true);
                  } else {
                     stack.getOrCreateTag().putBoolean("thedulling_wand_held_was_noai", false);
                  }

                  this.doFollowTeleport(server, player, stack, held);
                  stack.getOrCreateTag().putLong("thedulling_wand_last_drain", server.getGameTime());
               }
            }

            if (held != null && held.isAlive()) {
               if (held instanceof Player hp && (hp.isCreative() || hp.isSpectator())) {
                  this.releaseHeld(server, stack);
                  return;
               }

               if (!this.isValidTarget(held) || this.shouldForceRelease(player, held)) {
                  this.releaseHeld(server, stack);
                  return;
               }

               held.addEffect(new MobEffectInstance(MobEffects.GLOWING, 10, 0, false, false, false));
               this.doFollowTeleport(server, player, stack, held);
               long now = server.getGameTime();
               long last = stack.getOrCreateTag().getLong("thedulling_wand_last_drain");
               if (now - last >= 20L) {
                  int manaCost = getCurrentManaDrain(player);
                  if (manaCost > 0 && !ManaPlayerData.spendMana(player, manaCost)) {
                     this.releaseHeld(server, stack);
                     player.releaseUsingItem();
                     return;
                  }

                  stack.getOrCreateTag().putLong("thedulling_wand_last_drain", now);
               }
            }
         }
      }
   }

   public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
      if (level.isClientSide) {
         if (user instanceof Player p) {
            removeSpeedCancelClient(p);
         }
      } else {
         this.releaseHeld((ServerLevel)level, stack);
      }
   }

   private LivingEntity findEntityToGrab(ServerLevel server, Player player) {
      Vec3 eye = player.getEyePosition();
      Vec3 dir = player.getLookAngle().normalize();
      Vec3 end = eye.add(dir.scale(16.0));
      AABB box = new AABB(eye, end).inflate(2.0);
      List<LivingEntity> candidates = server.getEntitiesOfClass(LivingEntity.class, box, ex -> {
         if (!ex.isAlive()) {
            return false;
         } else if (ex == player) {
            return false;
         } else if (ex.isPassenger() || ex.isVehicle()) {
            return false;
         } else if (ex instanceof ArmorStand) {
            return false;
         } else {
            if (ex instanceof Player p && (p.isCreative() || p.isSpectator())) {
               return false;
            }

            if (!this.isValidTarget(ex)) {
               return false;
            } else {
               if (!player.isCreative()) {
                  AABB bb = ex.getBoundingBox();
                  double vol = Math.max(0.0, bb.getXsize()) * Math.max(0.0, bb.getYsize()) * Math.max(0.0, bb.getZsize());
                  if (vol > 27.0) {
                     return false;
                  }
               }

               double tx = clamp0to1(projectParam(eye, dir, ex.position()));
               Vec3 closestx = eye.add(dir.scale(tx * 16.0));
               if (ex.position().distanceTo(closestx) > 2.0) {
                  return false;
               } else {
                  Vec3 target = ex.position().add(0.0, (double)ex.getBbHeight() * 0.5, 0.0);
                  return hasLineOfSight(server, eye, target);
               }
            }
         }
      });
      if (candidates.isEmpty()) {
         return null;
      } else {
         LivingEntity best = null;
         double bestScore = Double.MAX_VALUE;

         for (LivingEntity e : candidates) {
            double t = clamp0to1(projectParam(eye, dir, e.position()));
            Vec3 closest = eye.add(dir.scale(t * 16.0));
            double score = e.position().distanceToSqr(closest);
            if (score < bestScore) {
               bestScore = score;
               best = e;
            }
         }

         return best;
      }
   }

   private boolean isValidTarget(LivingEntity e) {
      if (this.hasBossBarReflect(e)) {
         return false;
      } else {
         ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
         if (key != null) {
            String path = key.getPath();
            if (path.equals("stain") || path.equals("protector") || path.equals("dulltower") || path.equals("warpmind")) {
               return false;
            }
         }

         return true;
      }
   }

   private boolean hasBossBarReflect(Entity e) {
      try {
         Class<?> serverBoss = Class.forName("net.minecraft.server.level.ServerBossEvent");

         for (Field f : e.getClass().getDeclaredFields()) {
            if (serverBoss.isAssignableFrom(f.getType())) {
               f.setAccessible(true);
               Object val = f.get(e);
               if (val != null) {
                  return true;
               }
            }
         }
      } catch (Throwable var9) {
      }

      try {
         String n = e.getClass().getName().toLowerCase();
         if (n.contains("enderdragon") || n.contains("witherboss")) {
            return true;
         }
      } catch (Throwable var8) {
      }

      return false;
   }

   private boolean shouldForceRelease(Player holder, Entity held) {
      if (held.level() != holder.level()) {
         return true;
      } else if (!held.isAlive()) {
         return true;
      } else if (!held.isPassenger() && !held.isVehicle()) {
         if (held.distanceToSqr(holder) > 400.0) {
            return true;
         } else {
            BlockPos pos = BlockPos.containing(held.getX(), held.getY(), held.getZ());
            return !holder.level().hasChunkAt(pos);
         }
      } else {
         return true;
      }
   }

   private static boolean hasLineOfSight(ServerLevel level, Vec3 from, Vec3 to) {
      ClipContext ctx = new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, null);
      BlockHitResult hit = level.clip(ctx);
      return hit == null || hit.getType() == Type.MISS;
   }

   private static Vec3 losClamp(ServerLevel level, Vec3 from, Vec3 intended) {
      ClipContext ctx = new ClipContext(from, intended, Block.COLLIDER, Fluid.NONE, null);
      BlockHitResult hit = level.clip(ctx);
      if (hit != null && hit.getType() != Type.MISS) {
         Vec3 hp = hit.getLocation();
         Vec3 dir = intended.subtract(from).normalize();
         return hp.add(-dir.x * 0.1, -dir.y * 0.1, -dir.z * 0.1);
      } else {
         return intended;
      }
   }

   private static int getCurrentManaDrain(Player player) {
      double totalCost = Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get()));
      return Mth.ceil(totalCost);
   }

   private void doFollowTeleport(ServerLevel server, Player player, ItemStack stack, LivingEntity held) {
      double holdDist = getHoldDist(stack);
      Vec3 eye = player.getEyePosition();
      Vec3 look = player.getLookAngle().normalize();
      Vec3 intended = eye.add(look.scale(holdDist)).add(0.0, 0.5, 0.0);
      Vec3 holdPos = losClamp(server, eye, intended);
      Vec3 mobCenter = held.position().add(0.0, (double)held.getBbHeight() * 0.5, 0.0);
      ClipContext ctx = new ClipContext(mobCenter, holdPos, Block.COLLIDER, Fluid.NONE, null);
      BlockHitResult hit = server.clip(ctx);
      if (hit != null && hit.getType() == Type.BLOCK) {
         Vec3 hp = hit.getLocation();
         Vec3 dir = holdPos.subtract(mobCenter).normalize();
         holdPos = hp.add(-dir.x * 0.1, -dir.y * 0.1, -dir.z * 0.1);
      }

      double targetY = holdPos.y - (double)held.getBbHeight() * 0.5;
      held.teleportTo(holdPos.x, targetY, holdPos.z);
      held.setDeltaMovement(Vec3.ZERO);
      held.hasImpulse = true;
      held.hurtMarked = true;
      held.setNoGravity(true);
      held.setOnGround(false);
      held.fallDistance = 0.0F;
      float yaw = (float)(Mth.atan2(-look.x, look.z) * (180.0 / Math.PI));
      held.setYRot(yaw);
      held.setYBodyRot(yaw);
      held.setYHeadRot(yaw);
   }

   private void setHeldEntity(ItemStack stack, LivingEntity target) {
      stack.getOrCreateTag().putUUID("thedulling_wand_hold_uuid", target.getUUID());
   }

   private LivingEntity getHeldEntity(ServerLevel server, ItemStack stack) {
      if (stack.hasTag() && stack.getTag().hasUUID("thedulling_wand_hold_uuid")) {
         UUID id = stack.getTag().getUUID("thedulling_wand_hold_uuid");
         return server.getEntity(id) instanceof LivingEntity le ? le : null;
      } else {
         return null;
      }
   }

   private void releaseHeld(ServerLevel server, ItemStack stack) {
      LivingEntity held = this.getHeldEntity(server, stack);
      if (held != null) {
         try {
            held.setNoGravity(false);
            held.setDeltaMovement(Vec3.ZERO);
            if (held instanceof Mob m) {
               boolean was = stack.getOrCreateTag().getBoolean("thedulling_wand_held_was_noai");
               m.setNoAi(was);
            }
         } catch (Throwable var6) {
         }
      }

      if (stack.hasTag()) {
         stack.getTag().remove("thedulling_wand_hold_uuid");
         stack.getTag().remove("thedulling_wand_held_was_noai");
         stack.getTag().remove("thedulling_wand_last_drain");
      }
   }

   @OnlyIn(Dist.CLIENT)
   private static void applySpeedCancelClient(Player p) {
      AttributeInstance inst = p.getAttribute(Attributes.MOVEMENT_SPEED);
      if (inst != null && !inst.hasModifier(SPEED_MOD)) {
         inst.addTransientModifier(SPEED_MOD);
      }
   }

   @OnlyIn(Dist.CLIENT)
   private static void removeSpeedCancelClient(Player p) {
      AttributeInstance inst = p.getAttribute(Attributes.MOVEMENT_SPEED);
      if (inst != null && inst.hasModifier(SPEED_MOD)) {
         inst.removeModifier(SPEED_MOD);
      }
   }

   private static double getHoldDist(ItemStack stack) {
      CompoundTag tag = stack.getOrCreateTag();
      if (!tag.contains("thedulling_wand_hold_dist")) {
         tag.putDouble("thedulling_wand_hold_dist", 3.5);
         return 3.5;
      } else {
         return Mth.clamp(tag.getDouble("thedulling_wand_hold_dist"), 1.5, 12.0);
      }
   }

   private static void setHoldDist(ItemStack stack, double v) {
      stack.getOrCreateTag().putDouble("thedulling_wand_hold_dist", Mth.clamp(v, 1.5, 12.0));
   }

   private static double clamp0to1(double v) {
      return v < 0.0 ? 0.0 : (v > 1.0 ? 1.0 : v);
   }

   private static double projectParam(Vec3 eye, Vec3 dirNorm, Vec3 epos) {
      Vec3 rel = epos.subtract(eye);
      return rel.dot(dirNorm) / 16.0;
   }

   public static void registerNetwork() {
      ThedullingMod.addNetworkMessage(
         WandofAbductionItem.AdjustHoldDistC2SPacket.class,
         WandofAbductionItem.AdjustHoldDistC2SPacket::encode,
         WandofAbductionItem.AdjustHoldDistC2SPacket::decode,
         WandofAbductionItem.AdjustHoldDistC2SPacket::handle
      );
   }

   public static class AdjustHoldDistC2SPacket {
      private final boolean mainHand;
      private final double value;

      public AdjustHoldDistC2SPacket(boolean mainHand, double value) {
         this.mainHand = mainHand;
         this.value = value;
      }

      public static void encode(WandofAbductionItem.AdjustHoldDistC2SPacket msg, FriendlyByteBuf buf) {
         buf.writeBoolean(msg.mainHand);
         buf.writeDouble(msg.value);
      }

      public static WandofAbductionItem.AdjustHoldDistC2SPacket decode(FriendlyByteBuf buf) {
         return new WandofAbductionItem.AdjustHoldDistC2SPacket(buf.readBoolean(), buf.readDouble());
      }

      public static void handle(WandofAbductionItem.AdjustHoldDistC2SPacket msg, Supplier<Context> ctxSup) {
         Context ctx = ctxSup.get();
         ctx.enqueueWork(() -> {
            ServerPlayer sp = ctx.getSender();
            if (sp != null) {
               ItemStack stack = msg.mainHand ? sp.getMainHandItem() : sp.getOffhandItem();
               if (stack.getItem() instanceof WandofAbductionItem) {
                  WandofAbductionItem.setHoldDist(stack, msg.value);
               }
            }
         });
         ctx.setPacketHandled(true);
      }
   }

   @EventBusSubscriber(
      modid = "thedulling",
      value = {Dist.CLIENT},
      bus = Bus.FORGE
   )
   public static class ClientHooks {
      @SubscribeEvent
      public static void onScroll(MouseScrollingEvent e) {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.player != null) {
            Player p = mc.player;
            ItemStack main = p.getMainHandItem();
            ItemStack off = p.getOffhandItem();
            ItemStack using = ItemStack.EMPTY;
            boolean mainHand = false;
            if (main.getItem() instanceof WandofAbductionItem && p.isUsingItem() && p.getUseItem() == main) {
               using = main;
               mainHand = true;
            } else {
               if (!(off.getItem() instanceof WandofAbductionItem) || !p.isUsingItem() || p.getUseItem() != off) {
                  return;
               }

               using = off;
               mainHand = false;
            }

            double delta = e.getScrollDelta();
            if (delta != 0.0) {
               double cur = WandofAbductionItem.getHoldDist(using);
               double step = p.isShiftKeyDown() ? 0.2 : 0.5;
               double next = Mth.clamp(cur + (delta > 0.0 ? step : -step), 1.5, 12.0);
               WandofAbductionItem.setHoldDist(using, next);

               try {
                  ThedullingMod.PACKET_HANDLER.sendToServer(new WandofAbductionItem.AdjustHoldDistC2SPacket(mainHand, next));
               } catch (Throwable var16) {
               }

               e.setCanceled(true);
            }
         }
      }
   }
}
