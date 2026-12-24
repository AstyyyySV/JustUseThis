package cc.mochi.utils.keybinding.simulation;

import net.minecraft.client.util.InputUtil.Key;

interface ClickSimulator$NativeInput {
   void keyDown(Key key);

   void down(int intValue);

   void keyUp(Key key);

   void up(int intValue);

   void tap(int intValue);

   void keyTap(Key key);
}
