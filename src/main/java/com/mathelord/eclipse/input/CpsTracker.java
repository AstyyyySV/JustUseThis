package com.mathelord.eclipse.input;

import java.util.ArrayDeque;
import java.util.Deque;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.orbit.EventHandler;

public final class CpsTracker {
   private static final CpsTracker INSTANCE = new CpsTracker();
   private static final long WINDOW_MS = 1000L;
   private final Deque<Long> leftClicks = new ArrayDeque<>();
   private final Deque<Long> rightClicks = new ArrayDeque<>();
   private boolean initialized;
   private int syntheticLeftEventsToIgnore;
   private int syntheticRightEventsToIgnore;
   private long lastSyntheticLeftAt;
   private long lastSyntheticRightAt;

   private CpsTracker() {
   }

   public static void init() {
      if (!INSTANCE.initialized) {
         MeteorClient.EVENT_BUS.subscribe(INSTANCE);
         INSTANCE.initialized = true;
      }
   }

   public static void recordSyntheticMouseButton(int button) {
      long now = System.currentTimeMillis();
      if (button == 0) {
         INSTANCE.record(INSTANCE.leftClicks, now);
         INSTANCE.syntheticLeftEventsToIgnore++;
         INSTANCE.lastSyntheticLeftAt = now;
      } else if (button == 1) {
         INSTANCE.record(INSTANCE.rightClicks, now);
         INSTANCE.syntheticRightEventsToIgnore++;
         INSTANCE.lastSyntheticRightAt = now;
      }
   }

   public static void recordDirectRightClick() {
      INSTANCE.record(INSTANCE.rightClicks, System.currentTimeMillis());
   }

   public static void recordDirectLeftClick() {
      INSTANCE.record(INSTANCE.leftClicks, System.currentTimeMillis());
   }

   public static int leftCps() {
      return INSTANCE.count(INSTANCE.leftClicks, System.currentTimeMillis());
   }

   public static int rightCps() {
      return INSTANCE.count(INSTANCE.rightClicks, System.currentTimeMillis());
   }

   public static int totalCps() {
      long now = System.currentTimeMillis();
      return INSTANCE.count(INSTANCE.leftClicks, now) + INSTANCE.count(INSTANCE.rightClicks, now);
   }

   @EventHandler(
      priority = 200
   )
   private void onMouseButton(MouseClickEvent event) {
      if (event.action == KeyAction.Press) {
         long now = System.currentTimeMillis();
         if (event.button() == 0) {
            if (this.consumeSyntheticEcho(true, now)) {
               return;
            }

            this.record(this.leftClicks, now);
         } else if (event.button() == 1) {
            if (this.consumeSyntheticEcho(false, now)) {
               return;
            }

            this.record(this.rightClicks, now);
         }
      }
   }

   private boolean consumeSyntheticEcho(boolean left, long now) {
      int pending = left ? this.syntheticLeftEventsToIgnore : this.syntheticRightEventsToIgnore;
      long lastSyntheticAt = left ? this.lastSyntheticLeftAt : this.lastSyntheticRightAt;
      if (pending <= 0) {
         return false;
      } else if (now - lastSyntheticAt <= 50L) {
         if (left) {
            this.syntheticLeftEventsToIgnore--;
         } else {
            this.syntheticRightEventsToIgnore--;
         }

         return true;
      } else {
         if (left) {
            this.syntheticLeftEventsToIgnore = 0;
         } else {
            this.syntheticRightEventsToIgnore = 0;
         }

         return false;
      }
   }

   private void record(Deque<Long> clicks, long now) {
      this.prune(clicks, now);
      clicks.addLast(now);
   }

   private int count(Deque<Long> clicks, long now) {
      this.prune(clicks, now);
      return clicks.size();
   }

   private void prune(Deque<Long> clicks, long now) {
      while (!clicks.isEmpty() && now - clicks.peekFirst() >= 1000L) {
         clicks.removeFirst();
      }
   }
}
