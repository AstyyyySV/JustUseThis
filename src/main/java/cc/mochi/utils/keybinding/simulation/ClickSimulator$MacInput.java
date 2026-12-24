package cc.mochi.utils.keybinding.simulation;

import com.sun.jna.Pointer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;

final class ClickSimulator$MacInput implements ClickSimulator$NativeInput {
   private static final int EVENT_RIGHT_DOWN = 3;
   private static final int EVENT_RIGHT_UP = 4;
   private static final Map<Integer, Short> MAC_MAP = new HashMap<>();

   private static final int EVENT_LEFT_DOWN = 1;
   private static final int EVENT_LEFT_UP = 2;
   private static final int EVENT_OTHER_DOWN = 25;
   private static final int EVENT_OTHER_UP = 26;

   @Override
   public void up(int intValue) {
      postMouse(intValue, false);
   }

   @Override
   public void keyTap(Key key) {
      Short objectValue = macCode(key);
      if (objectValue != null) {
         postKey(objectValue, true);
         postKey(objectValue, false);
      }
   }

   static {
      MAC_MAP.put(65, (((short)0)));
      MAC_MAP.put(83, (((short)1)));
      MAC_MAP.put(68, (((short)2)));
      MAC_MAP.put(70, (((short)3)));
      MAC_MAP.put(72, (((short)4)));
      MAC_MAP.put(71, (((short)5)));
      MAC_MAP.put(90, (((short)6)));
      MAC_MAP.put(88, (((short)7)));
      MAC_MAP.put(67, (((short)8)));
      MAC_MAP.put(86, (((short)9)));
      MAC_MAP.put(66, (((short)11)));
      MAC_MAP.put(81, (((short)12)));
      MAC_MAP.put(87, (((short)13)));
      MAC_MAP.put(69, (((short)14)));
      MAC_MAP.put(82, (((short)15)));
      MAC_MAP.put(89, (((short)16)));
      MAC_MAP.put(84, (((short)17)));
      MAC_MAP.put(49, (((short)18)));
      MAC_MAP.put(50, (((short)19)));
      MAC_MAP.put(51, (((short)20)));
      MAC_MAP.put(52, (((short)21)));
      MAC_MAP.put(54, (((short)22)));
      MAC_MAP.put(53, (((short)23)));
      MAC_MAP.put(61, (((short)24)));
      MAC_MAP.put(57, (((short)25)));
      MAC_MAP.put(55, (((short)26)));
      MAC_MAP.put(45, (((short)27)));
      MAC_MAP.put(56, (((short)28)));
      MAC_MAP.put(48, (((short)29)));
      MAC_MAP.put(93, (((short)30)));
      MAC_MAP.put(79, (((short)31)));
      MAC_MAP.put(85, (((short)32)));
      MAC_MAP.put(91, (((short)33)));
      MAC_MAP.put(73, (((short)34)));
      MAC_MAP.put(80, (((short)35)));
      MAC_MAP.put(257, (((short)36)));
      MAC_MAP.put(76, (((short)37)));
      MAC_MAP.put(74, (((short)38)));
      MAC_MAP.put(39, (((short)39)));
      MAC_MAP.put(75, (((short)40)));
      MAC_MAP.put(59, (((short)41)));
      MAC_MAP.put(92, (((short)42)));
      MAC_MAP.put(44, (((short)43)));
      MAC_MAP.put(47, (((short)44)));
      MAC_MAP.put(78, (((short)45)));
      MAC_MAP.put(77, (((short)46)));
      MAC_MAP.put(46, (((short)47)));
      MAC_MAP.put(258, (((short)48)));
      MAC_MAP.put(32, (((short)49)));
      MAC_MAP.put(96, (((short)50)));
      MAC_MAP.put(259, (((short)51)));
      MAC_MAP.put(256, (((short)53)));
      MAC_MAP.put(343, (((short)55)));
      MAC_MAP.put(340, (((short)56)));
      MAC_MAP.put(280, (((short)57)));
      MAC_MAP.put(342, (((short)58)));
      MAC_MAP.put(341, (((short)59)));
      MAC_MAP.put(344, (((short)60)));
      MAC_MAP.put(346, (((short)61)));
      MAC_MAP.put(345, (((short)62)));
      MAC_MAP.put(294, (((short)96)));
      MAC_MAP.put(295, (((short)97)));
      MAC_MAP.put(296, (((short)98)));
      MAC_MAP.put(292, (((short)99)));
      MAC_MAP.put(297, (((short)100)));
      MAC_MAP.put(298, (((short)101)));
      MAC_MAP.put(300, (((short)103)));
      MAC_MAP.put(302, (((short)105)));
      MAC_MAP.put(305, (((short)106)));
      MAC_MAP.put(303, (((short)107)));
      MAC_MAP.put(299, (((short)109)));
      MAC_MAP.put(301, (((short)111)));
      MAC_MAP.put(304, (((short)113)));
      MAC_MAP.put(268, (((short)115)));
      MAC_MAP.put(266, (((short)116)));
      MAC_MAP.put(261, (((short)117)));
      MAC_MAP.put(293, (((short)118)));
      MAC_MAP.put(269, (((short)119)));
      MAC_MAP.put(291, (((short)120)));
      MAC_MAP.put(267, (((short)121)));
      MAC_MAP.put(290, (((short)122)));
      MAC_MAP.put(263, (((short)123)));
      MAC_MAP.put(262, (((short)124)));
      MAC_MAP.put(264, (((short)125)));
      MAC_MAP.put(265, (((short)126)));
   }

   @Override
   public void keyUp(Key key) {
      Short objectValue = macCode(key);
      if (objectValue != null) {
         postKey(objectValue, false);
      }
   }

   private static void postMouse(int intValue, boolean booleanValue) {
      int intValue2;
      byte byteValue22;
      switch (intValue) {
         case 0:
            intValue2 = booleanValue ? 1 : 2;
            byteValue22 = 0;
            break;
         case 1:
            intValue2 = booleanValue ? 3 : 4;
            byteValue22 = 1;
            break;
         default:
            intValue2 = booleanValue ? 25 : 26;
            byte byteValue2;
            switch (intValue) {
               case 2:
                  byteValue2 = 2;
                  break;
               case 3:
                  byteValue2 = 3;
                  break;
               case 4:
                  byteValue2 = 4;
                  break;
               default:
                  byteValue2 = 2;
            }

            byteValue22 = byteValue2;
      }

      Pointer pointer = ClickSimulator$MacInput$CoreGraphics.INSTANCE.CGEventCreateMouseEvent(null, intValue2, null, byteValue22);
      if (pointer != null) {
         ClickSimulator$MacInput$CoreGraphics.INSTANCE.CGEventPost(0, pointer);
         ClickSimulator$MacInput$CoreGraphics.INSTANCE.CFRelease(pointer);
      }
   }

   @Override
   public void keyDown(Key key) {
      Short objectValue = macCode(key);
      if (objectValue != null) {
         postKey(objectValue, true);
      }
   }

   private static Short macCode(Key key) {
      return key.getCategory() != Type.KEYSYM ? null : MAC_MAP.get(key.getCode());
   }

   private static void postKey(short shortValue, boolean booleanValue) {
      Pointer pointer = ClickSimulator$MacInput$CoreGraphics.INSTANCE.CGEventCreateKeyboardEvent(null, shortValue, booleanValue);
      if (pointer != null) {
         ClickSimulator$MacInput$CoreGraphics.INSTANCE.CGEventPost(0, pointer);
         ClickSimulator$MacInput$CoreGraphics.INSTANCE.CFRelease(pointer);
      }
   }

   @Override
   public void down(int intValue) {
      postMouse(intValue, true);
   }

   @Override
   public void tap(int intValue) {
      postMouse(intValue, true);
      postMouse(intValue, false);
   }

   public ClickSimulator$MacInput() {
   }
}
