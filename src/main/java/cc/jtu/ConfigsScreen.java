package cc.jtu;

import java.util.List;

/** Saved configs: type a name and save, tap a row to load. */
public final class ConfigsScreen extends SheetScreen {
   private static final Scroll list = new Scroll();
   private String status = "";
   private String deleting = "";

   @Override
   String title() {
      return "Configs";
   }

   private static ConfigManager configs() {
      return JtuClient.INSTANCE.getConfigManager();
   }

   @Override
   void body(float x, float y, float w, float h) {
      field("New config name", x, y, 240);
      float px = x + 248;
      px += chip("Save", px, y, true, () -> {
         String name = search.trim().replaceAll("[^\\p{L}\\p{N} _.-]", "");
         if (name.isEmpty()) {
            status = "Type a name first";
            return;
         }
         configs().updateState2(name);
         status = "Saved " + name;
         search = "";
      }) + 6;
      px += chip("Import clipboard", px, y, false, () -> {
         String name = configs().computeString2(search.isBlank() ? null : search.trim(), client.keyboard.getClipboard());
         status = name == null ? "The clipboard is not a config" : "Imported " + name;
      }) + 6;
      px += chip(deleting.equals("*") ? "Tap again to reset all" : "Reset all", px, y, false, () -> {
         if (deleting.equals("*")) {
            configs().updateState3();
            status = "Everything is back to default";
            deleting = "";
         } else {
            deleting = "*";
         }
      }) + 10;
      small(fit(status, (x + w - px) / 0.8F), px, y + 12, MUTED);

      // The menu layout is saved in the same folder; it is not a config.
      List<?> names = ((List<?>) configs().computeList()).stream().filter(entry -> !"gui".equals(String.valueOf(entry))).toList();
      float top = y + 32, view = h - 32;
      beginScroll(x, top, w, view, list);
      for (int i = 0; i < names.size(); i++) {
         String name = String.valueOf(names.get(i));
         float cy = top + i * 31 - list.offset;
         if (cy + 28 < top || cy > top + view) continue;
         row(x, cy, w);
         icon(0xf0c7, x + 16, cy + 14, WHITE);
         text(fit(name, w - 300), x + 32, cy + 14, WHITE);
         float bx = x + w - 6;
         bx -= chipWidth(deleting.equals(name) ? "Sure?" : "Delete");
         chip(deleting.equals(name) ? "Sure?" : "Delete", bx, cy + 2, false, () -> {
            if (deleting.equals(name)) {
               configs().updateState5(name);
               status = "Deleted " + name;
               deleting = "";
            } else {
               deleting = name;
            }
         });
         bx -= chipWidth("Copy") + 4;
         chip("Copy", bx, cy + 2, false, () -> {
            String json = configs().computeString(name);
            if (json != null) client.keyboard.setClipboard(json);
            status = json != null ? "Copied " + name : "Could not read " + name;
         });
         bx -= chipWidth("Overwrite") + 4;
         chip("Overwrite", bx, cy + 2, false, () -> {
            configs().updateState2(name);
            status = "Saved over " + name;
         });
         bx -= chipWidth("Load") + 4;
         chip("Load", bx, cy + 2, true, () -> {
            configs().updateState6(name);
            status = "Loaded " + name;
         });
      }
      endScroll();
      list.clamp(names.size() * 31, view);
      if (names.isEmpty()) text("No configs yet", x + 4, top + 14, FAINT);
   }

   private float chipWidth(String label) {
      return textWidth(label) + 22;
   }
}
