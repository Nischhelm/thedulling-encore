package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.AbstractMap.SimpleEntry;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModFluidTypes;
import net.mcreator.thedulling.init.ThedullingModFluids;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.init.ThedullingModMenus;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.init.ThedullingModPaintings;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.mcreator.thedulling.init.ThedullingModPotions;
import net.mcreator.thedulling.init.ThedullingModSounds;
import net.mcreator.thedulling.init.ThedullingModTabs;
import net.mcreator.thedulling.item.WandofAbductionItem;
import net.mcreator.thedulling.network.ClimateSyncPacket;
import net.mcreator.thedulling.network.EnchantedSyncS2CPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.util.thread.SidedThreadGroups;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod("thedulling")
public class ThedullingMod {
   public static final Logger LOGGER = LogManager.getLogger(ThedullingMod.class);
   public static final String MODID = "thedulling";
   private static final String PROTOCOL_VERSION = "1";
   public static final SimpleChannel PACKET_HANDLER = NetworkRegistry.newSimpleChannel(
      ResourceLocation.fromNamespaceAndPath("thedulling", "thedulling"), () -> "1", "1"::equals, "1"::equals
   );
   private static int messageID = 0;
   private static final Collection<SimpleEntry<Runnable, Integer>> workQueue = new ConcurrentLinkedQueue<>();

   public ThedullingMod() {
      MinecraftForge.EVENT_BUS.register(this);
      IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
      ThedullingModSounds.REGISTRY.register(bus);
      ThedullingModBlocks.REGISTRY.register(bus);
      ThedullingModItems.REGISTRY.register(bus);
      ThedullingModEntities.REGISTRY.register(bus);
      ThedullingModEnchantments.REGISTRY.register(bus);
      ThedullingModTabs.REGISTRY.register(bus);
      ThedullingModMobEffects.REGISTRY.register(bus);
      ThedullingModPotions.REGISTRY.register(bus);
      ThedullingModPaintings.REGISTRY.register(bus);
      ThedullingModParticleTypes.REGISTRY.register(bus);
      ThedullingModMenus.REGISTRY.register(bus);
      ThedullingModFluids.REGISTRY.register(bus);
      ThedullingModFluidTypes.REGISTRY.register(bus);
      ThedullingModAttributes.REGISTRY.register(bus);
      ModBiomeSources.init(bus);
      ThedullingModBlockEntities.BLOCK_ENTITIES.register(bus);
      ThedullingModRecipes.register(bus);
      SeamlessPortalNetwork.register();
      ThedullingmodMenus1.register(FMLJavaModLoadingContext.get().getModEventBus());
      ThedullingModFeatures.FEATURES.register(FMLJavaModLoadingContext.get().getModEventBus());
      addNetworkMessage(
         ScreenShakeS2CPacket.class,
         (msg, buf) -> ScreenShakeS2CPacket.encode(msg, buf),
         buf -> ScreenShakeS2CPacket.decode(buf),
         (msg, ctx) -> ScreenShakeS2CPacket.handle(msg, ctx)
      );
      addNetworkMessage(
         ScreenShakeStopS2CPacket.class,
         (msg, buf) -> ScreenShakeStopS2CPacket.encode(msg, buf),
         buf -> ScreenShakeStopS2CPacket.decode(buf),
         (msg, ctx) -> ScreenShakeStopS2CPacket.handle(msg, ctx)
      );
      addNetworkMessage(
         WandofAbductionItem.AdjustHoldDistC2SPacket.class,
         WandofAbductionItem.AdjustHoldDistC2SPacket::encode,
         WandofAbductionItem.AdjustHoldDistC2SPacket::decode,
         WandofAbductionItem.AdjustHoldDistC2SPacket::handle
      );
      addNetworkMessage(ClimateSyncPacket.class, ClimateSyncPacket::encode, ClimateSyncPacket::decode, ClimateSyncPacket::handle);
      addNetworkMessage(EnchantedSyncS2CPacket.class, EnchantedSyncS2CPacket::encode, EnchantedSyncS2CPacket::decode, EnchantedSyncS2CPacket::handle);
   }

   public static <T> void addNetworkMessage(
      Class<T> messageType, BiConsumer<T, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, T> decoder, BiConsumer<T, Supplier<Context>> messageConsumer
   ) {
      PACKET_HANDLER.registerMessage(messageID, messageType, encoder, decoder, messageConsumer);
      messageID++;
   }

   public static void queueServerWork(int tick, Runnable action) {
      if (Thread.currentThread().getThreadGroup() == SidedThreadGroups.SERVER) {
         workQueue.add(new SimpleEntry<>(action, tick));
      }
   }

   @SubscribeEvent
   public void tick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         List<SimpleEntry<Runnable, Integer>> actions = new ArrayList<>();
         workQueue.forEach(work -> {
            work.setValue(work.getValue() - 1);
            if (work.getValue() == 0) {
               actions.add((SimpleEntry<Runnable, Integer>)work);
            }
         });
         actions.forEach(e -> e.getKey().run());
         workQueue.removeAll(actions);
      }
   }
}
