package net.mcreator.thedulling;

import java.util.Optional;
import net.mcreator.thedulling.network.AdapticonBeaconS2CPacket;
import net.mcreator.thedulling.network.AdapticonBossHudS2CPacket;
import net.mcreator.thedulling.network.ApocalypseBeamPackets;
import net.mcreator.thedulling.network.ChaosBeamStartS2CPacket;
import net.mcreator.thedulling.network.ChaosBeamStopS2CPacket;
import net.mcreator.thedulling.network.ChronomancerVfxS2CPacket;
import net.mcreator.thedulling.network.ClimateSyncPacket;
import net.mcreator.thedulling.network.ConvictionChainsStartS2CPacket;
import net.mcreator.thedulling.network.ConvictionChainsStopS2CPacket;
import net.mcreator.thedulling.network.CurseBeamVfxS2CPacket;
import net.mcreator.thedulling.network.CurseChargeVfxS2CPacket;
import net.mcreator.thedulling.network.DarkEnergyAttackPackets;
import net.mcreator.thedulling.network.DaySpeedSyncS2CPacket;
import net.mcreator.thedulling.network.DeathBeamPackets;
import net.mcreator.thedulling.network.EnchantedSyncS2CPacket;
import net.mcreator.thedulling.network.EndingBeamPackets;
import net.mcreator.thedulling.network.FirstbornDeathNameS2CPacket;
import net.mcreator.thedulling.network.KerAttackVfxS2CPacket;
import net.mcreator.thedulling.network.KeresLeaderSpawnVfxS2CPacket;
import net.mcreator.thedulling.network.NullifierTotemActivationS2CPacket;
import net.mcreator.thedulling.network.SpawnColossusLaserS2CPacket;
import net.mcreator.thedulling.network.SpawnCrossBeamS2CPacket;
import net.mcreator.thedulling.network.SpawnDeathstormS2CPacket;
import net.mcreator.thedulling.network.SpawnLaserWallS2CPacket;
import net.mcreator.thedulling.network.SpawnWaveVfxS2CPacket;
import net.mcreator.thedulling.network.SpireBeaconS2CPacket;
import net.mcreator.thedulling.network.StatueSyncS2CPacket;
import net.mcreator.thedulling.network.UltimatePowerCastC2SPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class DullingNetwork {
   public static final String PROTO = "1";
   public static SimpleChannel CHANNEL;
   private static int id = 0;

   public static void init() {
      if (CHANNEL == null) {
         CHANNEL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath("thedulling", "main"), () -> "1", "1"::equals, "1"::equals);
         CHANNEL.registerMessage(id++, ScreenShakeS2CPacket.class, ScreenShakeS2CPacket::encode, ScreenShakeS2CPacket::decode, ScreenShakeS2CPacket::handle);
         CHANNEL.registerMessage(id++, ColdSyncS2CPacket.class, ColdSyncS2CPacket::encode, ColdSyncS2CPacket::decode, ColdSyncS2CPacket::handle);
         CHANNEL.registerMessage(id++, DullingFogS2CPacket.class, DullingFogS2CPacket::encode, DullingFogS2CPacket::decode, DullingFogS2CPacket::handle);
         CHANNEL.registerMessage(
            id++, BossBeaconBeamS2CPacket.class, BossBeaconBeamS2CPacket::encode, BossBeaconBeamS2CPacket::decode, BossBeaconBeamS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++, SpawnLightningVfxS2CPacket.class, SpawnLightningVfxS2CPacket::encode, SpawnLightningVfxS2CPacket::decode, SpawnLightningVfxS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++,
            FirstbornSpawnWindS2CPacket.class,
            FirstbornSpawnWindS2CPacket::encode,
            FirstbornSpawnWindS2CPacket::decode,
            FirstbornSpawnWindS2CPacket::handle
         );
         CHANNEL.registerMessage(id++, UniverseBeamS2CPacket.class, UniverseBeamS2CPacket::encode, UniverseBeamS2CPacket::decode, UniverseBeamS2CPacket::handle);
         CHANNEL.registerMessage(
            id++,
            FirstbornDeathNameS2CPacket.class,
            FirstbornDeathNameS2CPacket::encode,
            FirstbornDeathNameS2CPacket::decode,
            FirstbornDeathNameS2CPacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT)
         );
         CHANNEL.registerMessage(
            id++,
            FirstbornVortexTendrilS2CPacket.class,
            FirstbornVortexTendrilS2CPacket::encode,
            FirstbornVortexTendrilS2CPacket::decode,
            FirstbornVortexTendrilS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++, BloodRainSyncS2CPacket.class, BloodRainSyncS2CPacket::encode, BloodRainSyncS2CPacket::decode, BloodRainSyncS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++, EnchantedSyncS2CPacket.class, EnchantedSyncS2CPacket::encode, EnchantedSyncS2CPacket::decode, EnchantedSyncS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++, TimeReverseSyncS2CPacket.class, TimeReverseSyncS2CPacket::encode, TimeReverseSyncS2CPacket::decode, TimeReverseSyncS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++, ChronomancerVfxS2CPacket.class, ChronomancerVfxS2CPacket::encode, ChronomancerVfxS2CPacket::decode, ChronomancerVfxS2CPacket::handle
         );
         CHANNEL.registerMessage(id++, ClimateSyncPacket.class, ClimateSyncPacket::encode, ClimateSyncPacket::decode, ClimateSyncPacket::handle);
         CHANNEL.registerMessage(id++, StatueSyncS2CPacket.class, StatueSyncS2CPacket::encode, StatueSyncS2CPacket::decode, StatueSyncS2CPacket::handle);
         CHANNEL.registerMessage(
            id++,
            WandOfBuildingConfirmMessage.class,
            WandOfBuildingConfirmMessage::buffer,
            WandOfBuildingConfirmMessage::new,
            WandOfBuildingConfirmMessage::handler
         );
         CHANNEL.registerMessage(id++, ManaSyncS2CPacket.class, ManaSyncS2CPacket::toBytes, ManaSyncS2CPacket::new, ManaSyncS2CPacket::handle);
         CHANNEL.registerMessage(
            id++,
            ShockwavePackets.SpawnMessage.class,
            ShockwavePackets.SpawnMessage::encode,
            ShockwavePackets.SpawnMessage::decode,
            ShockwavePackets.SpawnMessage::handle
         );
         CHANNEL.registerMessage(
            id++, UltimatePowerCastC2SPacket.class, UltimatePowerCastC2SPacket::encode, UltimatePowerCastC2SPacket::decode, UltimatePowerCastC2SPacket::handle
         );
         CHANNEL.registerMessage(
            id++,
            TransparentPortalsRuleSyncS2CPacket.class,
            TransparentPortalsRuleSyncS2CPacket::encode,
            TransparentPortalsRuleSyncS2CPacket::decode,
            TransparentPortalsRuleSyncS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++, FirstbornBeaconS2CPacket.class, FirstbornBeaconS2CPacket::encode, FirstbornBeaconS2CPacket::decode, FirstbornBeaconS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++,
            DeathBeamPackets.SyncMessage.class,
            DeathBeamPackets.SyncMessage::encode,
            DeathBeamPackets.SyncMessage::decode,
            DeathBeamPackets.SyncMessage::handle
         );
         CHANNEL.registerMessage(
            id++,
            DeathBeamPackets.RemoveMessage.class,
            DeathBeamPackets.RemoveMessage::encode,
            DeathBeamPackets.RemoveMessage::decode,
            DeathBeamPackets.RemoveMessage::handle
         );
         CHANNEL.registerMessage(
            id++,
            DarkEnergyAttackPackets.SyncMessage.class,
            DarkEnergyAttackPackets.SyncMessage::encode,
            DarkEnergyAttackPackets.SyncMessage::decode,
            DarkEnergyAttackPackets.SyncMessage::handle
         );
         CHANNEL.registerMessage(
            id++,
            DarkEnergyAttackPackets.RemoveMessage.class,
            DarkEnergyAttackPackets.RemoveMessage::encode,
            DarkEnergyAttackPackets.RemoveMessage::decode,
            DarkEnergyAttackPackets.RemoveMessage::handle
         );
         CHANNEL.registerMessage(
            id++,
            AdapticonDeathAttackStartS2CPacket.class,
            AdapticonDeathAttackStartS2CPacket::encode,
            AdapticonDeathAttackStartS2CPacket::decode,
            AdapticonDeathAttackStartS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++,
            AdapticonBossBarStateS2CPacket.class,
            AdapticonBossBarStateS2CPacket::toBytes,
            AdapticonBossBarStateS2CPacket::new,
            AdapticonBossBarStateS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++, AdapticonMeteorFxS2CPacket.class, AdapticonMeteorFxS2CPacket::toBytes, AdapticonMeteorFxS2CPacket::new, AdapticonMeteorFxS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++, DefenseWaveStartS2CPacket.class, (packet, buf) -> packet.toBytes(buf), DefenseWaveStartS2CPacket::new, (packet, ctx) -> packet.handle(ctx)
         );
         CHANNEL.registerMessage(
            id++, CurseChargeVfxS2CPacket.class, CurseChargeVfxS2CPacket::encode, CurseChargeVfxS2CPacket::decode, CurseChargeVfxS2CPacket::handle
         );
         CHANNEL.registerMessage(id++, CurseBeamVfxS2CPacket.class, CurseBeamVfxS2CPacket::encode, CurseBeamVfxS2CPacket::decode, CurseBeamVfxS2CPacket::handle);
         CHANNEL.registerMessage(
            id++,
            EndingBeamPackets.SyncMessage.class,
            EndingBeamPackets.SyncMessage::buffer,
            EndingBeamPackets.SyncMessage::new,
            EndingBeamPackets.SyncMessage::handler
         );
         CHANNEL.registerMessage(
            id++, AdapticonBossHudS2CPacket.class, AdapticonBossHudS2CPacket::toBytes, AdapticonBossHudS2CPacket::new, AdapticonBossHudS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++,
            ApocalypseBeamPackets.StartMessage.class,
            ApocalypseBeamPackets.StartMessage::encode,
            ApocalypseBeamPackets.StartMessage::decode,
            ApocalypseBeamPackets.StartMessage::handle
         );
         CHANNEL.registerMessage(
            id++, ChaosBeamStartS2CPacket.class, ChaosBeamStartS2CPacket::encode, ChaosBeamStartS2CPacket::decode, ChaosBeamStartS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++, ChaosBeamStopS2CPacket.class, ChaosBeamStopS2CPacket::encode, ChaosBeamStopS2CPacket::decode, ChaosBeamStopS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++,
            SpawnPhaseBlinkVfxS2CPacket.class,
            SpawnPhaseBlinkVfxS2CPacket::encode,
            SpawnPhaseBlinkVfxS2CPacket::decode,
            SpawnPhaseBlinkVfxS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++,
            ConvictionChainsStartS2CPacket.class,
            ConvictionChainsStartS2CPacket::encode,
            ConvictionChainsStartS2CPacket::decode,
            ConvictionChainsStartS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++,
            ConvictionChainsStopS2CPacket.class,
            ConvictionChainsStopS2CPacket::encode,
            ConvictionChainsStopS2CPacket::decode,
            ConvictionChainsStopS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++,
            SpawnColossusLaserS2CPacket.class,
            SpawnColossusLaserS2CPacket::encode,
            SpawnColossusLaserS2CPacket::decode,
            SpawnColossusLaserS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++, SpawnLaserWallS2CPacket.class, SpawnLaserWallS2CPacket::buffer, SpawnLaserWallS2CPacket::new, SpawnLaserWallS2CPacket::handler
         );
         CHANNEL.registerMessage(
            id++, AdapticonBeaconS2CPacket.class, AdapticonBeaconS2CPacket::encode, AdapticonBeaconS2CPacket::decode, AdapticonBeaconS2CPacket::handle
         );
         CHANNEL.registerMessage(id++, SpireBeaconS2CPacket.class, SpireBeaconS2CPacket::encode, SpireBeaconS2CPacket::decode, SpireBeaconS2CPacket::handle);
         CHANNEL.registerMessage(
            id++,
            ChargeLightningStateS2CPacket.class,
            ChargeLightningStateS2CPacket::encode,
            ChargeLightningStateS2CPacket::decode,
            ChargeLightningStateS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++, SpawnCrossBeamS2CPacket.class, SpawnCrossBeamS2CPacket::buffer, SpawnCrossBeamS2CPacket::new, SpawnCrossBeamS2CPacket::handler
         );
         CHANNEL.registerMessage(
            id++,
            KeresLeaderSpawnVfxS2CPacket.class,
            KeresLeaderSpawnVfxS2CPacket::encode,
            KeresLeaderSpawnVfxS2CPacket::decode,
            KeresLeaderSpawnVfxS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++, SpawnDeathstormS2CPacket.class, SpawnDeathstormS2CPacket::buffer, SpawnDeathstormS2CPacket::new, SpawnDeathstormS2CPacket::handler
         );
         CHANNEL.registerMessage(
            id++,
            NullifierTotemActivationS2CPacket.class,
            NullifierTotemActivationS2CPacket::encode,
            NullifierTotemActivationS2CPacket::decode,
            NullifierTotemActivationS2CPacket::handle
         );
         CHANNEL.registerMessage(id++, KerAttackVfxS2CPacket.class, KerAttackVfxS2CPacket::encode, KerAttackVfxS2CPacket::decode, KerAttackVfxS2CPacket::handle);
         CHANNEL.registerMessage(
            id++, HolyVassalGlyphS2CPacket.class, HolyVassalGlyphS2CPacket::encode, HolyVassalGlyphS2CPacket::decode, HolyVassalGlyphS2CPacket::handle
         );
         CHANNEL.registerMessage(
            id++, EnragementSyncS2CPacket.class, EnragementSyncS2CPacket::buffer, EnragementSyncS2CPacket::new, EnragementSyncS2CPacket::handler
         );
         CHANNEL.registerMessage(id++, SpawnWaveVfxS2CPacket.class, SpawnWaveVfxS2CPacket::encode, SpawnWaveVfxS2CPacket::decode, SpawnWaveVfxS2CPacket::handle);
         CHANNEL.registerMessage(id++, DaySpeedSyncS2CPacket.class, DaySpeedSyncS2CPacket::buffer, DaySpeedSyncS2CPacket::new, DaySpeedSyncS2CPacket::handler);
      }
   }
}
