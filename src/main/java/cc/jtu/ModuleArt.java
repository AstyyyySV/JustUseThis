package cc.jtu;

/** Which combat tab a module sits in and which icon it gets, decided by its name. */
final class ModuleArt {
   static final String[] TABS = {"All", "Sword", "Mace", "Spear", "Crystal", "Cart"};
   private static final String[] RENDER_TABS = {"All", "Effects", "HUD", "World"};
   private static final String[] PLAIN_TABS = {"All"};

   private static final int SWORD = 0xe001, SWORDS = 0xe002, AXE = 0xe003, DROPLET = 0xe004, BOMB = 0xe005,
         FLAME = 0xe006, BOW = 0xe007, HEART = 0xe008, BOX = 0xe009, POTION = 0xe00a, REFRESH = 0xe00b,
         HISTORY = 0xe00c, ROCKET = 0xe00d, PEARL = 0xe00e, WEB = 0xe00f, PICKAXE = 0xe010, USERS = 0xe012,
         CHART = 0xe013, CODE = 0xe014;
   private static final int SHIELD = 0xf3ed, MACE = 0xf6e3, GEM = 0xf3a5, ANCHOR = 0xf13d, CART = 0xf07a,
         TARGET = 0xf140, CROSSHAIR = 0xf05b, POINTER = 0xf245, STRAFE = 0xf362, ZAP = 0xf0e7, APPLE = 0xf5d1,
         BOT = 0xf544, WIND = 0xf72e, EYE = 0xf06e, STEPS = 0xf70c, GRID = 0xf009, GEAR = 0xf013, USER = 0xf007,
         SAVE = 0xf0c7, KEYS = 0xf11c, MONITOR = 0xf390, X = 0xf00d;

   /** First match wins, so the more specific words come first. */
   private static final Object[][] ICONS = {
      {"PvP AI", BOT}, {"Cart Refill", REFRESH}, {"Pot Refill", REFRESH}, {"Xbow", BOW}, {"Crossbow", BOW}, {"Cart", CART},
      {"Shield Drain", AXE}, {"Shield Breaker", AXE}, {"Stun", AXE}, {"Drain", DROPLET}, {"Lava", FLAME}, {"Web", WEB},
      {"Hit Cob", WEB}, {"Elytra", ROCKET}, {"Wind", WIND}, {"Mace", MACE}, {"Breach", MACE}, {"Triple Tap", MACE},
      {"Anchor Explo", BOMB}, {"Anchor", ANCHOR}, {"Obsidian", BOX}, {"Ghost Place", BOX}, {"Crystal", GEM},
      {"Totem", HEART}, {"Shield", SHIELD}, {"Armor", SHIELD}, {"Spear", SWORDS}, {"Lunge", ZAP}, {"Pearl", PEARL},
      {"Silent Aim", CROSSHAIR}, {"Silent Aura", SWORDS}, {"Aim", TARGET}, {"Gap", APPLE}, {"Pot", POTION}, {"Debuff", POTION}, {"Crit", ZAP},
      {"Trigger", POINTER}, {"Clicker", POINTER}, {"Click Gui", GRID}, {"Click", POINTER}, {"Strafe", STRAFE},
      {"Spacing", STRAFE}, {"W Tap", STRAFE}, {"Snap Tap", KEYS}, {"Flick", REFRESH}, {"Backtrack", HISTORY},
      {"Combo", SWORDS}, {"Kill Aura", SWORDS}, {"Reach", TARGET}, {"HitSelect", CROSSHAIR}, {"Hit", SWORD},
      {"Weapon", SWORDS}, {"Sword", SWORD}, {"Knockback", SWORD}, {"Anti Miss", CROSSHAIR}, {"Anti Bot", BOT},
      {"Anti Action", X}, {"Friends", USERS}, {"Config", SAVE}, {"Theme", EYE}, {"Hud", MONITOR}, {"Stats", CHART},
      {"Key Binds", KEYS}, {"Keystrokes", KEYS}, {"Script", CODE}, {"Tool", PICKAXE}, {"Break", PICKAXE}, {"Nick", USER},
      {"Free Cam", EYE}, {"ESP", EYE}, {"Sprint", STEPS}, {"Speed", STEPS}, {"Jump", STEPS}, {"Scaffold", BOX},
      {"Gravity", STEPS}, {"Self Destruct", BOMB}};

   private ModuleArt() {}

   static int icon(Module module) {
      String name = module.getName();
      if (module.getCategory() == ModuleCategory.SCRIPTS) return CODE;
      for (Object[] entry : ICONS) if (name.contains((String) entry[0])) return (Integer) entry[1];
      return module.getCategory() == ModuleCategory.RENDER ? 0xf06e : GEAR;
   }

   static int tabIcon(String tab) {
      return switch (tab) {
         case "Sword" -> SWORD;
         case "Mace" -> MACE;
         case "Spear" -> SWORDS;
         case "Crystal" -> GEM;
         case "Cart" -> CART;
         default -> 0xe011;
      };
   }

   /** Only the two fighting categories are split into tabs. */
   static boolean tabbed(ModuleCategory category) {
      return category == ModuleCategory.COMBAT;
   }

   static String group(Module module) {
      String name = module.getName();
      if (has(name, "Cart", "Xbow", "Crossbow")) return "Cart";
      if (has(name, "Shield Drain")) return "Mace";
      if (has(name, "Spear", "Lunge")) return "Spear";
      if (has(name, "Crystal", "Anchor", "Totem", "Drain", "Web", "Lava", "Hit Cob", "Ghost Place", "Anti Action")
            && !has(name, "Totem Hit")) return "Crystal";
      if (has(name, "Mace", "Wind", "Elytra", "Breach", "Stun", "Triple Tap", "Pearl")) return "Mace";
      return "Sword";
   }

   /** The sub-tabs the panel shows under a category. */
   static String[] tabs(ModuleCategory category) {
      return category == ModuleCategory.COMBAT ? TABS : category == ModuleCategory.RENDER ? RENDER_TABS : PLAIN_TABS;
   }

   static boolean inTab(Module module, String tab) {
      if (tab.equals("All")) return true;
      if (module.getCategory() == ModuleCategory.COMBAT) return group(module).equals(tab);
      if (module.getCategory() != ModuleCategory.RENDER) return true;
      String name = module.getName();
      String group = has(name, "Watermark", "Array", "Coordinates", "Potions", "Armor", "Stats", "Key Binds", "Keystrokes",
            "Notifications", "Island", "HUD", "Hud", "Cooldown", "Combo", "Crosshair") ? "HUD"
            : has(name, "Full Bright", "Atmosphere", "ESP", "Outline", "Name Tags", "Trajectories", "Tracers", "Marker", "Fireflies") ? "World"
            : "Effects";
      return group.equals(tab);
   }

   private static boolean has(String name, String... words) {
      for (String word : words) if (name.contains(word)) return true;
      return false;
   }
}
