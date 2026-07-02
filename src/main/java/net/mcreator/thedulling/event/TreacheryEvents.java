package net.mcreator.thedulling.event;

import net.mcreator.thedulling.item.TreacheryItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class TreacheryEvents {
   private static final ResourceLocation EYE_PARTICLE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "eye");
   private static final int LEAP_FAILSAFE_TICKS = 200;

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent e) {
      if (e.phase == Phase.END) {
         Player p = e.player;
         if (p != null) {
            if (p.level() instanceof ServerLevel level) {
               CompoundTag nbt = p.getPersistentData();
               if (nbt.getBoolean("thedulling_treachery_leap_active")) {
                  long start = nbt.getLong("thedulling_treachery_leap_start_tick");
                  long now = level.getGameTime();
                  if (start > 0L && now - start > 200L) {
                     nbt.putBoolean("thedulling_treachery_leap_active", false);
                     nbt.putBoolean("thedulling_treachery_leap_left_ground", false);
                  } else {
                     boolean leftGround = nbt.getBoolean("thedulling_treachery_leap_left_ground");
                     if (!leftGround) {
                        if (!p.onGround()) {
                           nbt.putBoolean("thedulling_treachery_leap_left_ground", true);
                        }
                     } else {
                        if (p.onGround()) {
                           nbt.putBoolean("thedulling_treachery_leap_active", false);
                           nbt.putBoolean("thedulling_treachery_leap_left_ground", false);
                           double x = p.getX();
                           double y = p.getY();
                           double z = p.getZ();
                           level.explode(p, x, y, z, 5.0F, ExplosionInteraction.TNT);
                           SimpleParticleType eye = getEyeParticle();
                           if (eye != null) {
                              level.sendParticles(eye, x, y + 0.2, z, 70, 2.0, 0.6, 2.0, 0.02);
                           }

                           playModSound(level, BlockPos.containing(x, y, z), "thedulling:impact", 1.0F, 1.0F);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent e) {
      if (!e.isCanceled()) {
         if (e.getEntity() instanceof Player p) {
            if (e.getSource().is(DamageTypes.EXPLOSION) || e.getSource().is(DamageTypes.PLAYER_EXPLOSION)) {
               if (isHoldingTreachery(p)) {
                  e.setCanceled(true);
               }
            }
         }
      }
   }

   private static boolean isHoldingTreachery(Player p) {
      ItemStack main = p.getMainHandItem();
      ItemStack off = p.getOffhandItem();
      return main != null && main.getItem() instanceof TreacheryItem || off != null && off.getItem() instanceof TreacheryItem;
   }

   private static SimpleParticleType getEyeParticle() {
      ParticleType<?> t = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(EYE_PARTICLE_ID);
      return t instanceof SimpleParticleType s ? s : null;
   }

   private static void playModSound(ServerLevel level, BlockPos pos, String id, float volume, float pitch) {
      SoundEvent s = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath(id));
      if (s != null) {
         level.playSound(null, pos, s, SoundSource.PLAYERS, volume, pitch);
      }
   }
}
