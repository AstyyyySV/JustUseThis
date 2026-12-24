package cc.mochi.utils.keybinding.simulation;

import java.util.concurrent.DelayQueue;

final class ClickSimulator$HoldScheduler {
   private static volatile Thread thread;
   private static final DelayQueue<ClickSimulator$HoldScheduler$Release> QUEUE = new DelayQueue<>();

   private ClickSimulator$HoldScheduler() {
   }

   public static void schedule(long longValue, Runnable runnable) {
      Thread thread2 = thread;
      if (thread2 == null) {
         synchronized (ClickSimulator$HoldScheduler.class) {
            thread2 = thread;
            if (thread2 == null) {
               thread2 = new Thread(() -> loop(), "mochi-input-release");
               thread2.setDaemon(true);
               thread = thread2;
               thread2.start();
            }
         }
      }

      QUEUE.put(new ClickSimulator$HoldScheduler$Release(System.nanoTime() + Math.max(1L, longValue) * 1000000L, runnable));
   }

   private static void loop() {
      while (true) {
         try {
            QUEUE.take().run();
         } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            return;
         }
      }
   }
}
