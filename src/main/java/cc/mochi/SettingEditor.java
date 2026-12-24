package cc.mochi;

import java.util.ArrayList;
import java.util.List;

public final class SettingEditor {
   private final TextInputModel textInputModel;

   public int intState;
   private final DropdownState dropdownState = new DropdownState();

   private Rect rect;

   private int intState2;

   public Setting setting;
   private final KeybindCapture keybindCapture;

   private ItemListSetting itemListSetting;

   private ColorSetting colorSetting;

   private ChoiceSetting choiceSetting;

   private StringSetting stringSetting;
   private Setting numericSetting;
   private final TextInputModel textInputModel2;
   private final String string;
   private final ColorPicker colorPicker = new ColorPicker();

   private Rect rect2;

   public static TextInputModel getTextInputModel(SettingEditor settingEditor) {
      return settingEditor.textInputModel;
   }

   public static ColorSetting getColorSetting(SettingEditor settingEditor) {
      return settingEditor.colorSetting;
   }

   private static Rect computeRectForRect(Rect rect3, float floatValue, float floatValue2) {
      float floatValue3 = rect3.getWidth() * 0.5F;
      return new Rect(floatValue - floatValue3, floatValue2 - 8.0F, floatValue3, 16.0F);
   }

   public static StringSetting getStringSetting(SettingEditor settingEditor) {
      return settingEditor.stringSetting;
   }

   public static void setIntState2(SettingEditor settingEditor, int intState22) {
      settingEditor.intState2 = intState22;
   }

   private static float computeFloat(double doubleValue, double doubleValue2, double doubleValue3) {
      return doubleValue3 <= doubleValue2 ? 0.0F : UiContext.clampUnit((float)((doubleValue - doubleValue2) / (doubleValue3 - doubleValue2)));
   }

   public float computeFloatForUiContext(UiContext uiContext, List list, float floatValue, float floatValue2, float floatValue3, UiLayer uiLayer, Rect rect3, float floatValue4) {
      float floatValue22 = floatValue2;

      for (Setting setting2 : (java.lang.Iterable<Setting>)(java.lang.Iterable<?>)(list)) {
         float floatValue6 = uiContext.getAnimations().animateTo(this.computeStringForSetting(setting2, "reveal"), setting2.isVisible() ? 1.0F : 0.0F, 0.06F);
         if (!(floatValue6 <= 0.005F)) {
            float height = 0.0F;
            if (setting2 instanceof ColorSetting var14) {
               float floatValue8 = uiContext.animateToggle(this.computeStringForSetting(setting2, "picker"), getColorSetting(this) == var14, 0.06F);
               height = floatValue8 * (ColorPicker.computeFloatForColorSetting2(var14) + 6.0F);
            } else if (setting2 instanceof ItemListSetting var15) {
               float floatValue9 = uiContext.animateToggle(this.computeStringForSetting(setting2, "items"), getItemListSetting(this) == var15, 0.06F);
               height = floatValue9 * 141.0F;
            }

            float floatValue10 = computeFloatForSetting(setting2, floatValue3) + height;
            float floatValue11 = floatValue10 * floatValue6;
            Rect rect4 = new Rect(floatValue, floatValue22, floatValue3, floatValue11);
            if (rect4.bottom() >= rect3.getY() - 40.0F && rect4.getY() <= rect3.bottom() + 40.0F) {
               boolean booleanValue = floatValue6 < 0.999F;
               if (booleanValue) {
                  uiContext.getUiRenderContext().pushClip(rect4.getX() - 2.0F, rect4.getY(), rect4.getWidth() + 4.0F, rect4.getHeight());
               }

               Rect rect5 = booleanValue ? rect3.intersection(rect4) : rect3;
               this.updateStateForUiContext(uiContext, setting2, new Rect(floatValue, floatValue22, floatValue3, computeFloatForSetting(setting2, floatValue3)), uiLayer, rect5, floatValue4 * floatValue6 * floatValue6, height);
               if (booleanValue) {
                  uiContext.getUiRenderContext().popClip();
               }
            }

            floatValue22 += floatValue11 + 2.0F * floatValue6;
         }
      }

      return floatValue22 - floatValue2;
   }

   public static void setRect2(SettingEditor settingEditor, Rect rect22) {
      settingEditor.rect2 = rect22;
   }

   private static void select(ChoiceSetting choiceSetting2, String string2) {
      choiceSetting2.select(string2);
   }

   public SettingEditor(String string2, KeybindCapture keybindCapture2) {
      this.textInputModel2 = new TextInputModel(64);
      this.intState = -1;
      this.textInputModel = new TextInputModel(32);
      this.string = string2;
      this.keybindCapture = keybindCapture2;
   }

   public static void setItemListSetting(SettingEditor settingEditor, ItemListSetting itemListSetting2) {
      settingEditor.itemListSetting = itemListSetting2;
   }

   private void updateStateForItemListSetting(ItemListSetting itemListSetting2) {
      this.updateStateForItemListSetting2(itemListSetting2);
   }

   public void updateState() {
      this.updateState2();
      getDropdownState(this).resetBooleanState();
      this.choiceSetting = null;
      this.colorSetting = null;
      this.numericSetting = null;
      this.setting = null;
      this.intState = -1;
      setItemListSetting(this, null);
      this.textInputModel.updateState2();
      setIntState2(this, 0);
      setRect2(this, null);
   }

   private static void updateStateForHotbarSlotSetting(HotbarSlotSetting hotbarSlotSetting, int intValue) {
      if (hotbarSlotSetting.getSlot() != intValue) {
         hotbarSlotSetting.setSlot(intValue);
         ClientSounds.updateState4();
      }
   }

   public static DropdownState getDropdownState(SettingEditor settingEditor) {
      return settingEditor.dropdownState;
   }

   private void setIntState22(int intState22) {
      setIntState2(this, intState22);
   }

   private void updateStateForUiContext(UiContext uiContext, Setting setting2, Rect rect3, UiLayer uiLayer, Rect rect4, float floatValue, float height) {
      ThemeSnapshot themeSnapshot2 = uiContext.getThemeSnapshot();
      Rect rect5 = rect3.intersection(rect4);
      boolean hovered = uiContext.isHovered(rect5, uiLayer);
      float floatValue3 = uiContext.animateHover(this.computeStringForSetting(setting2, "hover"), hovered || this.setting == setting2);
      PanelRenderer.updateStateForUiContext(uiContext, new Rect(rect3.getX(), rect3.getY(), rect3.getWidth(), rect3.getHeight() + height), 7.0F, floatValue3, floatValue);
      float floatValue2 = rect3.getY() + (computeFloatForSetting2(setting2) == 22.0F ? rect3.getHeight() / 2.0F : 10.0F);
      if (!setting2.isDefault()) {
         uiContext.getUiRenderContext().fillCircle(rect3.getX() + 3.2F, floatValue2, 1.6F, UiContext.multiplyAlpha(themeSnapshot2.getAccent2(), floatValue));
      }

      float floatValue5 = this.computeFloatForUiContext2(uiContext, setting2, rect3.getWidth());
      String text = uiContext.ellipsize(setting2.getName(), TextStyle.LABEL, rect3.getWidth() - 16.0F - floatValue5 - 4.0F);
      uiContext.drawVerticallyCenteredText(text, rect3.getX() + 8.0F, floatValue2, TextStyle.LABEL, UiContext.multiplyAlpha(UiContext.blendColors(themeSnapshot2.getSecondaryText2(), themeSnapshot2.getPrimaryText(), 0.6F + 0.4F * floatValue3), floatValue));
      uiContext.getInputRouter().addPressRegion(rect5, uiLayer, (intValue, doubleValue, doubleValue2) -> this.updateStateForSetting(setting2, uiContext, rect3, intValue, doubleValue, doubleValue2));
      float x = rect3.right() - 8.0F;
      if (setting2 instanceof BooleanSetting var16) {
         PanelHeaderRenderer.updateStateForUiContext(uiContext, this.computeStringForSetting(setting2, "toggle"), PanelHeaderRenderer.createRect(x, floatValue2), var16.getValue(), floatValue3, floatValue);
      } else if (setting2 instanceof DoubleSetting var17) {
         if (this.numericSetting == setting2 && this.textInputModel.getBooleanState2()) {
            TextInputWidget.updateStateForUiContext(uiContext, this.computeStringForSetting(setting2, "number"), new Rect(x - 64.0F, rect3.getY() + 2.0F, 64.0F, 16.0F), uiLayer, this.textInputModel, "", null, floatValue);
         } else {
            this.updateStateForUiContext2(uiContext, setting2, rect3, x, computeFloat(var17.getValue(), var17.getMinimum(), var17.getMaximum()), NumericSettingFormatter.computeStringForSetting(setting2, var17.getValue()), hovered, uiLayer, rect4, floatValue);
         }
      } else if (setting2 instanceof DecimalSetting var18) {
         if (this.numericSetting == setting2 && this.textInputModel.getBooleanState2()) {
            TextInputWidget.updateStateForUiContext(uiContext, this.computeStringForSetting(setting2, "number"), new Rect(x - 64.0F, rect3.getY() + 2.0F, 64.0F, 16.0F), uiLayer, this.textInputModel, "", null, floatValue);
         } else {
            this.updateStateForUiContext2(uiContext, setting2, rect3, x, computeFloat(var18.getValue(), var18.getMinimum(), var18.getMaximum()), NumericSettingFormatter.computeStringForSetting(setting2, var18.getValue()), hovered, uiLayer, rect4, floatValue);
         }
      } else if (setting2 instanceof DoubleRangeSetting var19) {
         String text2 = NumericSettingFormatter.computeStringForSetting(setting2, var19.getLowerValue2()) + " – " + NumericSettingFormatter.computeStringForSetting(setting2, var19.getUpperValue3());
         boolean booleanValue = this.setting == setting2;
         uiContext.drawRightAlignedText(text2, x, floatValue2, TextStyle.SMALL, UiContext.multiplyAlpha(booleanValue ? themeSnapshot2.getAccentText2() : themeSnapshot2.getSecondaryText2(), floatValue));
         float x2 = rect3.getX() + 8.0F;
         float width = rect3.getWidth() - 16.0F;
         SliderWidgets.updateStateForUiContext2(
            uiContext,
            this.computeStringForSetting(setting2, "rail"),
            x2,
            rect3.getY() + 22.0F,
            width,
            computeFloat(var19.getLowerValue2(), var19.getMinimum3(), var19.getMaximum()),
            computeFloat(var19.getUpperValue3(), var19.getMinimum3(), var19.getMaximum()),
            hovered,
            booleanValue ? this.intState : -1,
            floatValue
         );
      } else if (setting2 instanceof ChoiceSetting var20) {
         Rect rect6 = computeRectForUiContext(uiContext, var20, x, floatValue2, rect3.getWidth());
         boolean booleanValue2 = getDropdownState(this).getBooleanState() && this.choiceSetting == var20;
         float progress = uiContext.animateHover(this.computeStringForSetting(setting2, "mode"), uiContext.isHovered(rect6.intersection(rect4), uiLayer) || booleanValue2);
         uiContext.getUiRenderContext().fillRoundedRect(rect6.getX(), rect6.getY(), rect6.getWidth(), rect6.getHeight(), 6.0F, UiContext.multiplyAlpha(UiContext.blendColors(themeSnapshot2.getSurfaceSunken(), themeSnapshot2.getSurfaceRaised(), progress), floatValue));
         uiContext.getUiRenderContext().strokeRoundedRect(rect6.getX(), rect6.getY(), rect6.getWidth(), rect6.getHeight(), 6.0F, 1.0F, UiContext.multiplyAlpha(UiContext.blendColors(themeSnapshot2.getHairline2(), themeSnapshot2.getAccent2(), 0.5F * progress), floatValue));
         uiContext.drawVerticallyCenteredText(uiContext.ellipsize(var20.getSelected(), TextStyle.SMALL, rect6.getWidth() - 20.0F), rect6.getX() + 7.0F, rect6.centerY(), TextStyle.SMALL, UiContext.multiplyAlpha(themeSnapshot2.getPrimaryText(), floatValue));
         UiShapeRenderer.updateStateForUiRenderContext3(uiContext.getUiRenderContext(), booleanValue2 ? Icon.CHEVRON_UP : Icon.CHEVRON_DOWN, rect6.right() - 8.0F, rect6.centerY(), 7.0F, UiContext.multiplyAlpha(themeSnapshot2.getSecondaryText2(), floatValue));
      } else if (setting2 instanceof ColorSetting var21) {
         Rect rect7 = new Rect(x - 22.0F, floatValue2 - 5.5F, 22.0F, 11.0F);
         uiContext.getUiRenderContext().fillRoundedRect(rect7.getX(), rect7.getY(), rect7.getWidth(), rect7.getHeight(), 4.0F, UiContext.multiplyAlpha(ThemeSnapshot.computeColorForColor(var21.getValue()), floatValue));
         uiContext.getUiRenderContext().strokeRoundedRect(rect7.getX(), rect7.getY(), rect7.getWidth(), rect7.getHeight(), 4.0F, 1.0F, UiContext.multiplyAlpha(UiContext.blendColors(themeSnapshot2.getHairline2(), themeSnapshot2.getPrimaryText(), 0.3F * floatValue3), floatValue));
         if (height > 0.5F) {
            float floatValue10 = rect3.getY() + 22.0F + 2.0F;
            uiContext.getUiRenderContext().pushClip(rect3.getX(), floatValue10 - 2.0F, rect3.getWidth(), height);
            getColorPicker(this)
               .updateStateForUiContext2(
                  uiContext,
                  this.computeStringForSetting(setting2, "pick"),
                  var21,
                  rect3.getX() + 8.0F,
                  floatValue10,
                  rect3.getWidth() - 16.0F,
                  uiLayer,
                  rect4.intersection(new Rect(rect3.getX(), floatValue10 - 2.0F, rect3.getWidth(), height)),
                  floatValue
               );
            uiContext.getUiRenderContext().popClip();
         }
      } else if (setting2 instanceof StringSetting var22) {
         Rect rect8 = computeRectForRect(rect3, x, floatValue2);
         if (this.stringSetting == var22) {
            this.rect = rect8.intersection(rect4);
            TextInputWidget.updateStateForUiContext(uiContext, this.computeStringForSetting(setting2, "field"), rect8, uiLayer, this.textInputModel2, "", null, floatValue);
         } else {
            uiContext.getUiRenderContext().fillRoundedRect(rect8.getX(), rect8.getY(), rect8.getWidth(), rect8.getHeight(), 6.0F, UiContext.multiplyAlpha(themeSnapshot2.getSurfaceSunken(), floatValue));
            uiContext.getUiRenderContext().strokeRoundedRect(rect8.getX(), rect8.getY(), rect8.getWidth(), rect8.getHeight(), 6.0F, 1.0F, UiContext.multiplyAlpha(UiContext.blendColors(themeSnapshot2.getHairline2(), themeSnapshot2.getAccent2(), 0.3F * floatValue3), floatValue));
            String string4 = var22.getValue3() == null ? "" : var22.getValue3();
            uiContext.drawVerticallyCenteredText(
               uiContext.ellipsize(string4.isEmpty() ? "Empty" : string4, TextStyle.SMALL, rect8.getWidth() - 12.0F),
               rect8.getX() + 6.0F,
               rect8.centerY(),
               TextStyle.SMALL,
               UiContext.multiplyAlpha(string4.isEmpty() ? themeSnapshot2.getDisabledText2() : themeSnapshot2.getPrimaryText(), floatValue)
            );
         }
      } else if (setting2 instanceof KeybindSetting var23) {
         String string5 = KeybindCapture.computeString(var23.getKeyCode());
         KeybindCaptureState keybindCaptureState = getKeybindCapture(this).testKeybindSetting(var23) ? KeybindCaptureState.CAPTURING : (string5 == null ? KeybindCaptureState.EMPTY : KeybindCaptureState.BOUND);
         float floatValue11 = LabelWidgets.max2(uiContext, string5 == null ? "Bind" : string5);
         LabelWidgets.updateStateForUiContext(uiContext, new Rect(x - floatValue11, floatValue2 - 7.5F, floatValue11, 15.0F), string5, keybindCaptureState, floatValue3, floatValue);
      } else if (setting2 instanceof HotbarSlotSetting var24) {
         this.updateStateForUiContext3(uiContext, var24, rect3, uiLayer, rect4, floatValue);
      } else if (setting2 instanceof HotbarPatternSetting var25) {
         HotbarPatternEditor.updateStateForUiContext(uiContext, this.computeStringForSetting(setting2, "pattern"), var25, rect3.getX() + 8.0F, rect3.getY(), rect3.getWidth() - 16.0F, uiLayer, rect4, floatValue, !this.dropdownState.getBooleanState());
      } else if (setting2 instanceof ItemListSetting var26) {
         boolean booleanValue3 = !getDropdownState(this).getBooleanState();
         ItemListEditor.updateStateForUiContext3(uiContext, this.computeStringForSetting(setting2, "list"), var26, rect3, 8.0F, uiLayer, rect4, floatValue, booleanValue3, getItemListSetting(this) == var26, () -> this.updateStateForItemListSetting(var26));
         if (height > 0.5F) {
            float floatValue12 = rect3.bottom();
            Rect rect9 = new Rect(rect3.getX(), floatValue12 - 2.0F, rect3.getWidth(), height);
            uiContext.getUiRenderContext().pushClip(rect9.getX(), rect9.getY(), rect9.getWidth(), rect9.getHeight());
            Rect rect22 = rect4.intersection(rect9);
            ItemListEditor.computeRectForUiContext(
               uiContext,
               this.computeStringForSetting(setting2, "pick"),
               var26,
               rect3.getX() + 8.0F,
               floatValue12,
               rect3.getWidth() - 16.0F,
               uiLayer,
               rect22,
               floatValue,
               booleanValue3,
               getTextInputModel(this),
               getIntState2(this),
               intState22 -> this.setIntState22(intState22)
            );
            this.rect2 = rect22;
            uiContext.getUiRenderContext().popClip();
         }
      }
   }

   public static void setColorSetting(SettingEditor settingEditor, ColorSetting colorSetting2) {
      settingEditor.colorSetting = colorSetting2;
   }

   public static String getString(SettingEditor settingEditor) {
      return settingEditor.string;
   }

   public static TextInputModel getTextInputModel22(SettingEditor settingEditor) {
      return settingEditor.textInputModel2;
   }

   private void updateStateForUiContext2(UiContext uiContext, Setting setting2, Rect rect3, float x, float floatValue2, String text, boolean booleanValue, UiLayer uiLayer, Rect rect4, float floatValue3) {
      ThemeSnapshot themeSnapshot2 = uiContext.getThemeSnapshot();
      boolean booleanValue2 = this.setting == setting2;
      uiContext.drawRightAlignedText(text, x, rect3.getY() + 10.0F, TextStyle.SMALL, UiContext.multiplyAlpha(booleanValue2 ? themeSnapshot2.getAccentText2() : themeSnapshot2.getSecondaryText2(), floatValue3));
      SliderWidgets.updateStateForUiContext3(uiContext, this.computeStringForSetting(setting2, "rail"), rect3.getX() + 8.0F, rect3.getY() + 22.0F, rect3.getWidth() - 16.0F, floatValue2, booleanValue, booleanValue2, floatValue3);
   }

   public void updateState2() {
      this.rect = null;
      if (this.numericSetting != null && this.textInputModel.getBooleanState2()) {
         this.commitNumericSetting();
         this.numericSetting = null;
      }
      if (getStringSetting(this) != null) {
         getStringSetting(this).setValue(getTextInputModel22(this).toString());
         this.stringSetting = null;
         getTextInputModel22(this).updateState3(false);
      }

      getTextInputModel(this).updateState3(false);
   }

   public static List computeListForList(List list) {
      ArrayList arrayList = new ArrayList();

      for (Setting setting2 : (java.lang.Iterable<Setting>)(java.lang.Iterable<?>)(list)) {
         if (!(setting2 instanceof KeybindSetting var4) || !var4.allowsHoldMode()) {
            arrayList.add(setting2);
         }
      }

      return arrayList;
   }

   public static KeybindCapture getKeybindCapture(SettingEditor settingEditor) {
      return settingEditor.keybindCapture;
   }

   private static float computeFloatForSetting(Setting setting2, float floatValue) {
      if (setting2 instanceof HotbarPatternSetting var3) {
         return HotbarPatternEditor.computeFloat2(floatValue - 16.0F, var3.getString());
      } else {
         return setting2 instanceof ItemListSetting var2 ? ItemListEditor.computeFloat(var2.getItems().size(), floatValue - 16.0F) : computeFloatForSetting2(setting2);
      }
   }

   private float computeFloatForUiContext2(UiContext uiContext, Setting setting2, float floatValue) {
      if (setting2 instanceof BooleanSetting) {
         return 24.0F;
      } else if (setting2 instanceof DoubleSetting var7) {
         return uiContext.measureText(NumericSettingFormatter.computeStringForSetting(setting2, var7.getValue()), TextStyle.SMALL);
      } else if (setting2 instanceof DecimalSetting var6) {
         return uiContext.measureText(NumericSettingFormatter.computeStringForSetting(setting2, var6.getValue()), TextStyle.SMALL);
      } else if (setting2 instanceof DoubleRangeSetting) {
         return 46.0F;
      } else if (setting2 instanceof ChoiceSetting var5) {
         return min(uiContext, var5, floatValue);
      } else if (setting2 instanceof ColorSetting) {
         return 22.0F;
      } else if (setting2 instanceof StringSetting) {
         return floatValue * 0.5F;
      } else if (setting2 instanceof KeybindSetting) {
         return 30.0F;
      } else if (setting2 instanceof HotbarPatternSetting var4) {
         return HotbarPatternEditor.computeFloat3(var4.getString(), var4.hasPatterns());
      } else {
         return setting2 instanceof ItemListSetting ? 34.0F : 0.0F;
      }
   }

   public static Rect getRect(SettingEditor settingEditor) {
      return settingEditor.rect;
   }

   private static float min(UiContext uiContext, ChoiceSetting choiceSetting2, float floatValue) {
      return Math.min(floatValue * 0.55F, Math.max(52.0F, uiContext.measureText(choiceSetting2.getSelected(), TextStyle.SMALL) + 24.0F));
   }

   static void updateStateForDoubleRangeSetting(DoubleRangeSetting doubleRangeSetting, int intValue, float floatValue) {
      floatValue = UiContext.clampUnit(floatValue);
      double doubleValue = doubleRangeSetting.getMinimum3() + (double)floatValue * (doubleRangeSetting.getMaximum() - doubleRangeSetting.getMinimum3());
      if (intValue == 0) {
         doubleRangeSetting.setLowerValue(doubleValue);
      } else {
         doubleRangeSetting.setUpperValue(doubleValue);
      }
   }

   private static Rect computeRectForUiContext(UiContext uiContext, ChoiceSetting choiceSetting2, float floatValue, float floatValue2, float floatValue3) {
      float floatValue4 = min(uiContext, choiceSetting2, floatValue3);
      return new Rect(floatValue - floatValue4, floatValue2 - 8.0F, floatValue4, 16.0F);
   }

   private void updateStateForUiContext3(UiContext uiContext, HotbarSlotSetting hotbarSlotSetting, Rect rect3, UiLayer uiLayer, Rect rect4, float floatValue) {
      ThemeSnapshot themeSnapshot2 = uiContext.getThemeSnapshot();
      float floatValue2 = rect3.getX() + 8.0F;
      float floatValue3 = rect3.getWidth() - 16.0F;
      float floatValue4 = (floatValue3 - 24.0F) / 9.0F;
      float floatValue5 = rect3.getY() + 19.0F;

      for (int intValue = 1; intValue <= 9; intValue++) {
         Rect rect5 = new Rect(floatValue2 + (float)(intValue - 1) * (floatValue4 + 3.0F), floatValue5, floatValue4, 15.0F);
         boolean active = hotbarSlotSetting.getSlot() == intValue;
         float progress = uiContext.animateHover(this.computeStringForSetting(hotbarSlotSetting, "slot" + intValue), uiContext.isHovered(rect5.intersection(rect4), uiLayer));
         float progress2 = uiContext.animateToggle(this.computeStringForSetting(hotbarSlotSetting, "on" + intValue), active, 0.045F);
         uiContext.getUiRenderContext().fillRoundedRect(rect5.getX(), rect5.getY(), rect5.getWidth(), rect5.getHeight(), 4.0F, UiContext.multiplyAlpha(UiContext.blendColors(UiContext.blendColors(themeSnapshot2.getSurfaceSunken(), themeSnapshot2.getSurfaceRaised(), progress), themeSnapshot2.getAccent2(), progress2), floatValue));
         uiContext.getUiRenderContext().strokeRoundedRect(rect5.getX(), rect5.getY(), rect5.getWidth(), rect5.getHeight(), 4.0F, 1.0F, UiContext.multiplyAlpha(UiContext.blendColors(themeSnapshot2.getHairline2(), themeSnapshot2.getAccent2(), Math.max(progress2, 0.4F * progress)), floatValue));
         uiContext.drawCenteredText(String.valueOf(intValue), rect5.centerX(), rect5.centerY(), TextStyle.CAPTION, UiContext.multiplyAlpha(UiContext.blendColors(themeSnapshot2.getSecondaryText2(), themeSnapshot2.getOnAccent(), progress2), floatValue));
         int intValue2 = intValue;
         uiContext.getInputRouter().addClickRegion(rect5.intersection(rect4), uiLayer, () -> updateStateForHotbarSlotSetting(hotbarSlotSetting, intValue2));
      }
   }

   public static ItemListSetting getItemListSetting(SettingEditor settingEditor) {
      return settingEditor.itemListSetting;
   }

   static int computeIntForDoubleRangeSetting(DoubleRangeSetting doubleRangeSetting, int intValue, float floatValue) {
      double doubleValue = doubleRangeSetting.getMaximum() - doubleRangeSetting.getMinimum3();
      float floatValue2 = doubleValue <= 0.0 ? 0.0F : (float)((doubleRangeSetting.getLowerValue2() - doubleRangeSetting.getMinimum3()) / doubleValue);
      float floatValue3 = doubleValue <= 0.0 ? 1.0F : (float)((doubleRangeSetting.getUpperValue3() - doubleRangeSetting.getMinimum3()) / doubleValue);
      if (floatValue3 - floatValue2 <= 0.002F) {
         return floatValue >= floatValue3 ? 1 : 0;
      } else {
         return intValue != 0 && intValue != 1 ? (Math.abs(floatValue - floatValue2) <= Math.abs(floatValue - floatValue3) ? 0 : 1) : intValue;
      }
   }

   private void updateStateForItemListSetting2(ItemListSetting itemListSetting2) {
      boolean booleanState = getItemListSetting(this) != itemListSetting2;
      setItemListSetting(this, booleanState ? itemListSetting2 : null);
      getTextInputModel(this).updateState2();
      getTextInputModel(this).updateState3(booleanState);
      this.intState2 = 0;
      this.rect2 = null;
      ClientSounds.updateState5();
   }

   public void updateStateForUiContext4(UiContext uiContext, Rect rect3, float floatValue) {
      if (this.choiceSetting != null) {
         ChoiceSetting choiceSetting2 = this.choiceSetting;
         ArrayList arrayList = new ArrayList();

         for (String string2 : (java.lang.Iterable<String>)(java.lang.Iterable<?>)(choiceSetting2.getChoicesView())) {
            arrayList.add(MenuAction.createMenuAction3(string2, string2.equals(choiceSetting2.getSelected()), () -> select(choiceSetting2, string2)));
         }

         if (DropdownWidgets.computeRectForUiContext(uiContext, getString(this) + ".modeMenu", this.dropdownState, arrayList, rect3, floatValue) == null) {
            this.choiceSetting = null;
         }
      }
   }

   public static int getIntState2(SettingEditor settingEditor) {
      return settingEditor.intState2;
   }

   private String computeStringForSetting(Setting setting2, String string2) {
      return getString(this) + "." + System.identityHashCode(setting2) + "." + string2;
   }

   public static ColorPicker getColorPicker(SettingEditor settingEditor) {
      return settingEditor.colorPicker;
   }

   public boolean checkCondition(int intValue, boolean booleanValue) {
      if (getStringSetting(this) == null && getTextInputModel(this).getBooleanState2()) {
         if (intValue == 257 || intValue == 335 || intValue == 256) {
            if (intValue != 256 && this.numericSetting != null) {
               this.commitNumericSetting();
            }
            this.numericSetting = null;
            this.textInputModel.updateState3(false);
         } else if (this.textInputModel.checkCondition(intValue, booleanValue)) {
            this.intState2 = 0;
         }

         return true;
      } else if (getStringSetting(this) == null) {
         return false;
      } else if (intValue != 257 && intValue != 335 && intValue != 256) {
         if (this.textInputModel2.checkCondition(intValue, booleanValue)) {
            this.stringSetting.setValue(this.textInputModel2.toString());
         }

         return true;
      } else {
         this.updateState2();
         return true;
      }
   }

   public void updateState3(double pointX, double pointY) {
      if (getStringSetting(this) == null || getRect(this) == null || !this.rect.contains(pointX, pointY)) {
         if (getStringSetting(this) != null || !this.textInputModel.getBooleanState2() || this.rect2 == null || !this.rect2.contains(pointX, pointY)) {
            this.updateState2();
         }
      }
   }

   private void updateStateForSetting(Setting setting2, UiContext uiContext, Rect rect3, int intValue, double doubleValue, double doubleValue2) {
      if (intValue == 1) {
         if (setting2 instanceof KeybindSetting var9) {
            var9.setKeyCode(-1);
         } else {
            setting2.reset();
         }

         ClientSounds.updateState5();
      } else if (intValue == 0) {
         if ((setting2 instanceof DoubleSetting || setting2 instanceof DecimalSetting) && doubleValue >= rect3.right() - 82.0F) {
            this.numericSetting = setting2;
            double current = setting2 instanceof DoubleSetting value ? value.getValue() : ((DecimalSetting)setting2).getValue();
            this.textInputModel.updateState(NumericSettingFormatter.computeStringForSetting(setting2, current));
            this.textInputModel.updateState3(true);
            this.setting = setting2;
            ClientSounds.updateState5();
            return;
         }
         this.updateStateForUiContext5(uiContext, setting2, rect3, doubleValue);
      }
   }

   public boolean checkCondition2() {
      return getStringSetting(this) != null || getTextInputModel(this).getBooleanState2();
   }

   private void commitNumericSetting() {
      if (this.numericSetting == null) return;
      try {
         double value = Double.parseDouble(this.textInputModel.toString().trim().replace(',', '.'));
         if (this.numericSetting instanceof DoubleSetting setting2) setting2.setValue(value);
         else if (this.numericSetting instanceof DecimalSetting setting3) setting3.setValue(value);
      } catch (NumberFormatException ignored) {
         // Keep the previous value when the field is empty or malformed.
      }
   }

   public static ChoiceSetting getChoiceSetting(SettingEditor settingEditor) {
      return settingEditor.choiceSetting;
   }

   public boolean checkCondition3(char charValue) {
      if (this.stringSetting == null && getTextInputModel(this).getBooleanState2()) {
         if (this.textInputModel.checkCondition3(charValue)) {
            this.intState2 = 0;
         }

         return true;
      } else if (getStringSetting(this) == null) {
         return false;
      } else {
         if (getTextInputModel22(this).checkCondition3(charValue)) {
            getStringSetting(this).setValue(getTextInputModel22(this).toString());
         }

         return true;
      }
   }

   private static float computeFloatForSetting2(Setting setting2) {
      if (setting2 instanceof DoubleSetting || setting2 instanceof DecimalSetting || setting2 instanceof DoubleRangeSetting) {
         return 31.0F;
      } else {
         return !(setting2 instanceof HotbarSlotSetting) && !(setting2 instanceof HotbarPatternSetting) && !(setting2 instanceof ItemListSetting) ? 22.0F : 38.0F;
      }
   }

   public boolean checkCondition4() {
      if (this.dropdownState.getBooleanState()) {
         getDropdownState(this).resetBooleanState();
         return true;
      } else if (this.stringSetting != null) {
         this.updateState2();
         return true;
      } else if (this.textInputModel.getBooleanState2()) {
         this.textInputModel.updateState3(false);
         return true;
      } else if (this.itemListSetting != null) {
         setItemListSetting(this, null);
         setRect2(this, null);
         return true;
      } else if (this.colorSetting != null) {
         setColorSetting(this, null);
         return true;
      } else {
         return false;
      }
   }

   public static void setChoiceSetting(SettingEditor settingEditor, ChoiceSetting choiceSetting2) {
      settingEditor.choiceSetting = choiceSetting2;
   }

   public static void updateStateForSetting2(Setting setting2, float floatValue) {
      if (setting2 instanceof DoubleSetting var2) {
         var2.setValue(var2.getMinimum() + (double)floatValue * (var2.getMaximum() - var2.getMinimum()));
      } else if (setting2 instanceof DecimalSetting var3) {
         var3.setValue(var3.getMinimum() + (double)floatValue * (var3.getMaximum() - var3.getMinimum()));
      }
   }

   private void updateStateForUiContext5(UiContext uiContext, Setting setting2, Rect rect3, double doubleValue) {
      float floatValue = rect3.right() - 8.0F;
      float floatValue2 = rect3.getY() + (computeFloatForSetting2(setting2) == 22.0F ? rect3.getHeight() / 2.0F : 10.0F);
      if (setting2 instanceof BooleanSetting var8) {
         var8.toggle();
         ClientSounds.updateState4();
      } else if (setting2 instanceof DoubleSetting || setting2 instanceof DecimalSetting) {
         float floatValue3 = rect3.getX() + 8.0F;
         float floatValue4 = rect3.getWidth() - 16.0F;
         updateStateForSetting2(setting2, SliderWidgets.computeFloat(doubleValue, floatValue3, floatValue4));
         this.setting = setting2;
         ClientSounds.updateState();
         uiContext.getInputRouter().beginDrag(new NumberSliderDragHandler(this, setting2, floatValue3, floatValue4));
      } else if (setting2 instanceof DoubleRangeSetting var9) {
         float floatValue5 = rect3.getX() + 8.0F;
         float floatValue6 = rect3.getWidth() - 16.0F;
         float floatValue7 = SliderWidgets.computeFloat(doubleValue, floatValue5, floatValue6);
         this.intState = computeIntForDoubleRangeSetting(var9, -1, floatValue7);
         updateStateForDoubleRangeSetting(var9, this.intState, floatValue7);
         this.setting = setting2;
         ClientSounds.updateState();
         uiContext.getInputRouter().beginDrag(new RangeSliderDragHandler(this, floatValue5, floatValue6, var9));
      } else if (setting2 instanceof ChoiceSetting var10) {
         if (this.dropdownState.getBooleanState() && getChoiceSetting(this) == var10) {
            this.dropdownState.resetBooleanState();
            ClientSounds.updateState5();
            return;
         }

         Rect rect4 = computeRectForUiContext(uiContext, var10, floatValue, floatValue2, rect3.getWidth());
         setChoiceSetting(this, var10);
         this.dropdownState.updateState(this.computeStringForSetting(var10, "menu"), rect4.getX(), rect4.bottom() + 3.0F, Math.max(rect4.getWidth(), 112.0F));
         ClientSounds.updateState5();
      } else if (setting2 instanceof ColorSetting var11) {
         this.colorSetting = getColorSetting(this) == var11 ? null : var11;
         ClientSounds.updateState5();
      } else if (setting2 instanceof StringSetting var12) {
         if (getStringSetting(this) != var12) {
            this.stringSetting = var12;
            this.textInputModel2.updateState(var12.getValue3());
         }

         getTextInputModel22(this).updateState3(true);
         ClientSounds.updateState5();
      } else if (setting2 instanceof KeybindSetting var13) {
         getKeybindCapture(this).updateStateForKeybindSetting(var13, var13.getName());
      }
   }

}
