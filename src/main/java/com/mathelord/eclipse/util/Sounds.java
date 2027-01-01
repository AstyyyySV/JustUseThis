package com.mathelord.eclipse.util;

import net.minecraft.client.sound.AbstractSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.sound.SoundCategory;
import net.minecraft.client.sound.SoundInstance.AttenuationType;

public final class Sounds {
   private static final float BUTTON_CLICK_PITCH = 1.0F;
   private static final SoundCategory UI_CATEGORY = findUiCategory();

   private Sounds() {
   }

   public static SoundEvent buttonClick() {
      return SoundEvents.UI_BUTTON_CLICK.value();
   }

   public static SoundInstance buttonClickInstance(float volume) {
      return new Sounds.UiSoundInstance(buttonClick(), UI_CATEGORY, clampVolume(volume), 1.0F);
   }

   private static SoundCategory findUiCategory() {
      return SoundCategory.UI;
   }

   private static float clampVolume(float volume) {
      return !Float.isFinite(volume) ? 0.0F : Math.max(0.0F, Math.min(1.0F, volume));
   }

   private static final class UiSoundInstance extends AbstractSoundInstance {
      private UiSoundInstance(SoundEvent event, SoundCategory category, float volume, float pitch) {
         super(event, category, SoundInstance.createRandom());
         this.volume = volume;
         this.pitch = pitch;
         this.repeat = false;
         this.repeatDelay = 0;
         this.attenuationType = AttenuationType.NONE;
         this.relative = true;
         this.x = 0.0;
         this.y = 0.0;
         this.z = 0.0;
      }
   }
}
