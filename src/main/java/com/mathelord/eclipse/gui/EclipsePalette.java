package com.mathelord.eclipse.gui;

import meteordevelopment.meteorclient.utils.render.color.Color;

public record EclipsePalette(
   Color backdrop,
   Color panel,
   Color header,
   Color sidebar,
   Color content,
   Color row,
   Color rowHover,
   Color selected,
   Color border,
   Color muted,
   Color text,
   Color accent,
   Color toggleOff,
   Color toggleKnob
) {
   public static EclipsePalette current() {
      EclipseThemeMode mode = EclipseManager.themeMode();
      Color accent;
      if (mode == EclipseThemeMode.Rainbow) {
         accent = Color.fromHsv(System.currentTimeMillis() * 0.05 % 360.0, 0.78, 0.95);
      } else {
         accent = mode.accent();
      }

      int backdropAlpha = (int)Math.round(EclipseManager.backdropOpacity() * 255.0);
      return mode.isLight()
         ? new EclipsePalette(
            new Color(210, 213, 220, backdropAlpha),
            new Color(245, 246, 247, 248),
            new Color(236, 237, 240, 255),
            new Color(241, 242, 244, 255),
            new Color(248, 249, 250, 255),
            new Color(237, 238, 241, 238),
            new Color(226, 227, 231, 246),
            new Color(215, 216, 221, 255),
            new Color(198, 200, 206, 255),
            new Color(108, 110, 118, 255),
            new Color(22, 24, 30, 255),
            accent,
            new Color(188, 190, 196, 255),
            new Color(78, 81, 90, 255)
         )
         : new EclipsePalette(
            new Color(4, 5, 6, backdropAlpha),
            new Color(16, 17, 18, 248),
            new Color(10, 11, 12, 255),
            new Color(18, 19, 20, 255),
            new Color(21, 22, 23, 255),
            new Color(27, 28, 29, 238),
            new Color(35, 36, 37, 246),
            new Color(40, 41, 42, 255),
            new Color(48, 50, 52, 255),
            new Color(138, 140, 144, 255),
            new Color(236, 238, 240, 255),
            accent,
            new Color(52, 54, 56, 255),
            new Color(150, 153, 157, 255)
         );
   }
}
