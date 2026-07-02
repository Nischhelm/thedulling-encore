package net.mcreator.thedulling.debug;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.LongAdder;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@EventBusSubscriber(
   bus = Bus.FORGE,
   modid = "thedulling"
)
public final class PerfProbe {
   private static final Logger LOGGER = LogManager.getLogger("PerfProbe");
   public static volatile boolean ENABLED = false;
   private static final int SAMPLE_RATE = 1;
   private static final long REPORT_PERIOD_TICKS = 200L;
   private static final Map<String, PerfProbe.Stat> STATS = new Object2ObjectOpenHashMap();
   private static final ThreadLocal<PerfProbe.Entry> CURRENT = ThreadLocal.withInitial(PerfProbe.Entry::new);
   private static long lastReportTick = 0L;

   private PerfProbe() {
   }

   public static void begin(String name) {
      if (ENABLED) {
         PerfProbe.Entry e = CURRENT.get();
         if (e.depth++ == 0) {
            e.name = name;
            e.start = System.nanoTime();
            e.sampled = true;
         }
      }
   }

   public static void end(String name) {
      if (ENABLED) {
         PerfProbe.Entry e = CURRENT.get();
         if (e.depth > 0) {
            if (--e.depth == 0 && e.sampled) {
               long dur = System.nanoTime() - e.start;
               PerfProbe.Stat s = STATS.computeIfAbsent(name, k -> new PerfProbe.Stat());
               s.timeNanos.add(dur);
               s.calls.increment();
               if (dur > s.maxNanos.sum()) {
                  s.maxNanos.reset();
                  s.maxNanos.add(dur);
               }

               e.sampled = false;
            }
         }
      }
   }

   public static void count(String name, long units) {
      if (ENABLED) {
         PerfProbe.Stat s = STATS.computeIfAbsent(name, k -> new PerfProbe.Stat());
         s.units.add(units);
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent e) {
      if (e.phase == Phase.END && ENABLED) {
         long tick = (long)e.getServer().getTickCount();
         if (tick - lastReportTick >= 200L) {
            lastReportTick = tick;
            dumpAndReset(tick);
         }
      }
   }

   private static void dumpAndReset(long tick) {
      if (!STATS.isEmpty()) {
         Object2ObjectOpenHashMap<String, PerfProbe.Stat> snapshot = new Object2ObjectOpenHashMap();
         snapshot.putAll(STATS);
         STATS.clear();
         List<PerfProbe.Line> lines = snapshot.entrySet()
            .stream()
            .map(en -> PerfProbe.Line.from((String)en.getKey(), (PerfProbe.Stat)en.getValue()))
            .sorted(Comparator.<PerfProbe.Line>comparingLong(lx -> lx.totalNanos).reversed())
            .toList();
         LOGGER.info("==== PerfProbe @ tick {} ({} sections) ====", tick, lines.size());
         LOGGER.info(String.format("%-36s %8s %12s %12s %12s %10s", "Section", "Calls", "Total(ms)", "Avg(µs)", "Max(ms)", "Units"));

         for (int i = 0; i < Math.min(20, lines.size()); i++) {
            PerfProbe.Line l = lines.get(i);
            LOGGER.info(
               String.format(
                  "%-36s %8d %12.3f %12.3f %12.3f %10d",
                  trim(l.name, 36),
                  l.calls,
                  (double)l.totalNanos / 1000000.0,
                  l.calls == 0L ? 0.0 : (double)l.totalNanos / (double)l.calls / 1000.0,
                  (double)l.maxNanos / 1000000.0,
                  l.units
               )
            );
         }
      }
   }

   private static String trim(String s, int max) {
      return s.length() <= max ? s : s.substring(0, max - 1) + "…";
   }

   private static final class Entry {
      String name;
      long start;
      int depth;
      boolean sampled;
   }

   private static record Line(String name, long totalNanos, long calls, long maxNanos, long units) {
      static PerfProbe.Line from(String name, PerfProbe.Stat s) {
         return new PerfProbe.Line(name, s.timeNanos.sum(), s.calls.sum(), s.maxNanos.sum(), s.units.sum());
      }
   }

   private static final class Stat {
      final LongAdder timeNanos = new LongAdder();
      final LongAdder calls = new LongAdder();
      final LongAdder maxNanos = new LongAdder();
      final LongAdder units = new LongAdder();
   }
}
