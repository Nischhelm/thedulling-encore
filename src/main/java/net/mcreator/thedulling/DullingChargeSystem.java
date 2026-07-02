package net.mcreator.thedulling;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling"
)
public class DullingChargeSystem {
   private static final String CHARGED_TAG = "DullingCharged";
   private static final double LINK_RANGE = 6.0;
   private static final double LINK_RANGE_SQR = 36.0;
   private static final int MAX_LINKS_PER_UNIT = 2;
   private static final int NORMAL_DAMAGE_INTERVAL_TICKS = 5;
   private static final int ENRAGED_DAMAGE_INTERVAL_TICKS = 4;
   private static final int LINK_SCAN_INTERVAL_TICKS = 15;
   private static final int CHARGE_MODIFIER_REFRESH_INTERVAL_TICKS = 20;
   private static final float LINK_DAMAGE = 4.0F;
   private static final double VISUAL_RANGE = 96.0;
   private static final double VISUAL_RANGE_SQR = 9216.0;
   private static final UUID CHARGED_SPEED_UUID = UUID.fromString("c98e7f0d-74e6-4385-8843-45d340f6e825");
   private static final UUID CHARGED_KNOCKBACK_UUID = UUID.fromString("f49d98cf-19a8-486d-b4e6-d4819de8ccf0");
   private static final Map<ResourceKey<Level>, DullingChargeSystem.CachedChargeState> CACHED_STATES = new HashMap<>();
   private static final ResourceKey<DamageType> ELECTRON_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "electron_damage")
   );

   public static boolean isCharged(Entity entity) {
      return entity != null && entity.getPersistentData().getBoolean("DullingCharged");
   }

   public static void addCharge(LivingEntity entity) {
      setCharged(entity, true);
   }

   public static void removeCharge(LivingEntity entity) {
      setCharged(entity, false);
   }

   public static void setCharged(LivingEntity entity, boolean charged) {
      if (entity != null) {
         entity.getPersistentData().putBoolean("DullingCharged", charged);
         if (charged) {
            ensureChargeModifiers(entity);
         } else {
            removeChargeModifiers(entity);
         }
      }
   }

   public static boolean isDullingUnit(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else {
         return !entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? false
            : entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0;
      }
   }

   public static boolean isEnemyOfDulling(LivingEntity source, LivingEntity target) {
      if (source == null || target == null) {
         return false;
      } else if (!target.isAlive()) {
         return false;
      } else if (target.getType() == source.getType()) {
         return false;
      } else if (NoTargetNamespaceData.isEntityBlocked(source.level(), target)) {
         return false;
      } else {
         if (target instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
            return false;
         }

         return target.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? target.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
            : true;
      }
   }

   private static void ensureChargeModifiers(LivingEntity entity) {
      if (!entity.level().isClientSide()) {
         AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
         if (speed != null && speed.getModifier(CHARGED_SPEED_UUID) == null) {
            speed.addPermanentModifier(new AttributeModifier(CHARGED_SPEED_UUID, "Dulling charged speed", 0.2, Operation.MULTIPLY_TOTAL));
         }

         AttributeInstance knockback = entity.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
         if (knockback != null && knockback.getModifier(CHARGED_KNOCKBACK_UUID) == null) {
            knockback.addPermanentModifier(new AttributeModifier(CHARGED_KNOCKBACK_UUID, "Dulling charged knockback immunity", 1.0, Operation.ADDITION));
         }
      }
   }

   private static void removeChargeModifiers(LivingEntity entity) {
      if (!entity.level().isClientSide()) {
         AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
         if (speed != null && speed.getModifier(CHARGED_SPEED_UUID) != null) {
            speed.removeModifier(CHARGED_SPEED_UUID);
         }

         AttributeInstance knockback = entity.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
         if (knockback != null && knockback.getModifier(CHARGED_KNOCKBACK_UUID) != null) {
            knockback.removeModifier(CHARGED_KNOCKBACK_UUID);
         }
      }
   }

   @SubscribeEvent
   public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide()) {
         if (event.getEntity() instanceof LivingEntity living && isCharged(living)) {
            ensureChargeModifiers(living);
         }
      }
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      LivingEntity entity = event.getEntity();
      if (isCharged(entity)) {
         DamageSource source = event.getSource();
         if (source.is(DamageTypes.LIGHTNING_BOLT) || source.getDirectEntity() instanceof LightningBolt) {
            event.setCanceled(true);
            event.setAmount(0.0F);
         }
      }
   }

   @SubscribeEvent
   public static void onLivingKnockback(LivingKnockBackEvent event) {
      if (isCharged(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            for (ServerLevel level : server.getAllLevels()) {
               long gameTime = level.getGameTime();
               if (gameTime % 15L == 0L) {
                  rebuildLevelChargeState(level, gameTime);
               }

               DullingChargeSystem.CachedChargeState cachedState = CACHED_STATES.get(level.dimension());
               if (cachedState != null && !cachedState.links.isEmpty()) {
                  damageThroughLinks(level, cachedState.links, gameTime);
               }
            }
         }
      }
   }

   private static void rebuildLevelChargeState(ServerLevel level, long gameTime) {
      List<LivingEntity> chargedUnits = collectChargedDullingUnits(level);
      if (gameTime % 20L == 0L) {
         for (LivingEntity charged : chargedUnits) {
            ensureChargeModifiers(charged);
         }
      }

      List<DullingChargeSystem.ChargeLink> links = buildLinks(chargedUnits);
      spreadEnragementThroughLinks(links);
      CACHED_STATES.put(level.dimension(), new DullingChargeSystem.CachedChargeState(chargedUnits, links));
      sendVisualPackets(level, chargedUnits, links);
   }

   private static List<LivingEntity> collectChargedDullingUnits(ServerLevel level) {
      List<LivingEntity> result = new ArrayList<>();

      for (Entity entity : level.getAllEntities()) {
         if (entity instanceof LivingEntity) {
            LivingEntity living = (LivingEntity)entity;
            if (living.isAlive() && isCharged(living) && isDullingUnit(living)) {
               result.add(living);
            }
         }
      }

      return result;
   }

   private static void spreadEnragementThroughLinks(List<DullingChargeSystem.ChargeLink> links) {
      for (DullingChargeSystem.ChargeLink link : links) {
         LivingEntity a = link.a;
         LivingEntity b = link.b;
         if (a.isAlive() && b.isAlive()) {
            boolean aEnraged = EnragementManager.isEnraged(a);
            boolean bEnraged = EnragementManager.isEnraged(b);
            if (aEnraged && !bEnraged) {
               EnragementManager.start(b);
            } else if (bEnraged && !aEnraged) {
               EnragementManager.start(a);
            }
         }
      }
   }

   private static List<DullingChargeSystem.ChargeLink> buildLinks(List<LivingEntity> chargedUnits) {
      List<DullingChargeSystem.LinkCandidate> candidates = new ArrayList<>();

      for (int i = 0; i < chargedUnits.size(); i++) {
         LivingEntity a = chargedUnits.get(i);

         for (int j = i + 1; j < chargedUnits.size(); j++) {
            LivingEntity b = chargedUnits.get(j);
            double distSqr = a.distanceToSqr(b);
            if (distSqr <= 36.0) {
               candidates.add(new DullingChargeSystem.LinkCandidate(a, b, distSqr));
            }
         }
      }

      candidates.sort(Comparator.comparingDouble(candidatex -> candidatex.distanceSqr));
      List<DullingChargeSystem.ChargeLink> links = new ArrayList<>();
      DullingChargeSystem.LinkCounter counter = new DullingChargeSystem.LinkCounter();

      for (DullingChargeSystem.LinkCandidate candidate : candidates) {
         int aId = candidate.a.getId();
         int bId = candidate.b.getId();
         if (counter.get(aId) < 2 && counter.get(bId) < 2) {
            counter.add(aId);
            counter.add(bId);
            links.add(new DullingChargeSystem.ChargeLink(candidate.a, candidate.b));
         }
      }

      return links;
   }

   private static void damageThroughLinks(ServerLevel level, List<DullingChargeSystem.ChargeLink> links, long gameTime) {
      for (DullingChargeSystem.ChargeLink link : links) {
         LivingEntity a = link.a;
         LivingEntity b = link.b;
         if (a.isAlive() && b.isAlive() && isCharged(a) && isCharged(b) && !(a.distanceToSqr(b) > 36.0)) {
            boolean enragedLink = EnragementManager.isEnraged(a) && EnragementManager.isEnraged(b);
            int interval = enragedLink ? 4 : 5;
            if (gameTime % (long)interval == 0L) {
               Vec3 start = linkPoint(a);
               Vec3 end = linkPoint(b);
               AABB searchBox = makeSegmentBox(start, end).inflate(1.0);

               for (LivingEntity target : level.getEntitiesOfClass(
                  LivingEntity.class, searchBox, targetx -> targetx != a && targetx != b ? isEnemyOfDulling(a, targetx) : false
               )) {
                  if (target.getBoundingBox().inflate(0.35).clip(start, end).isPresent()) {
                     target.hurt(electronDamage(level), 4.0F);
                  }
               }
            }
         }
      }
   }

   private static Vec3 linkPoint(LivingEntity entity) {
      return entity.position().add(0.0, (double)entity.getBbHeight() * 0.5, 0.0);
   }

   private static AABB makeSegmentBox(Vec3 a, Vec3 b) {
      return new AABB(Math.min(a.x, b.x), Math.min(a.y, b.y), Math.min(a.z, b.z), Math.max(a.x, b.x), Math.max(a.y, b.y), Math.max(a.z, b.z));
   }

   private static DamageSource electronDamage(ServerLevel level) {
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ELECTRON_DAMAGE));
   }

   private static void sendVisualPackets(ServerLevel level, List<LivingEntity> chargedUnits, List<DullingChargeSystem.ChargeLink> links) {
      if (DullingNetwork.CHANNEL != null) {
         for (ServerPlayer player : level.players()) {
            Set<Integer> visibleCharged = new HashSet<>();
            List<ChargeLightningStateS2CPacket.LinkData> visibleLinks = new ArrayList<>();

            for (LivingEntity charged : chargedUnits) {
               if (player.distanceToSqr(charged) <= 9216.0) {
                  visibleCharged.add(charged.getId());
               }
            }

            for (DullingChargeSystem.ChargeLink link : links) {
               boolean aVisible = player.distanceToSqr(link.a) <= 9216.0;
               boolean bVisible = player.distanceToSqr(link.b) <= 9216.0;
               if (aVisible || bVisible) {
                  visibleCharged.add(link.a.getId());
                  visibleCharged.add(link.b.getId());
                  visibleLinks.add(new ChargeLightningStateS2CPacket.LinkData(link.a.getId(), link.b.getId()));
               }
            }

            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ChargeLightningStateS2CPacket(visibleCharged, visibleLinks));
         }
      }
   }

   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("chargedulling").requires(source -> source.hasPermission(2)))
               .executes(context -> {
                  ServerLevel level = ((CommandSourceStack)context.getSource()).getLevel();
                  Vec3 pos = ((CommandSourceStack)context.getSource()).getPosition();
                  AABB box = new AABB(pos, pos).inflate(16.0);
                  List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box, DullingChargeSystem::isDullingUnit);
                  int count = 0;

                  for (LivingEntity target : targets) {
                     addCharge(target);
                     count++;
                  }

                  int finalCount = count;
                  ((CommandSourceStack)context.getSource())
                     .sendSuccess(() -> Component.literal("Charged " + finalCount + " Dulling units within 16 blocks."), true);
                  return count;
               })
         );
   }

   private static class CachedChargeState {
      private final List<LivingEntity> chargedUnits;
      private final List<DullingChargeSystem.ChargeLink> links;

      private CachedChargeState(List<LivingEntity> chargedUnits, List<DullingChargeSystem.ChargeLink> links) {
         this.chargedUnits = chargedUnits;
         this.links = links;
      }
   }

   private static class ChargeLink {
      private final LivingEntity a;
      private final LivingEntity b;

      private ChargeLink(LivingEntity a, LivingEntity b) {
         this.a = a;
         this.b = b;
      }
   }

   private static class LinkCandidate {
      private final LivingEntity a;
      private final LivingEntity b;
      private final double distanceSqr;

      private LinkCandidate(LivingEntity a, LivingEntity b, double distanceSqr) {
         this.a = a;
         this.b = b;
         this.distanceSqr = distanceSqr;
      }
   }

   private static class LinkCounter {
      private final Map<Integer, Integer> counts = new HashMap<>();

      private int get(int id) {
         return this.counts.getOrDefault(id, 0);
      }

      private void add(int id) {
         this.counts.put(id, this.get(id) + 1);
      }
   }
}
