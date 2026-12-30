package cc.jtu;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;

/** Friends, whom the combat modules leave alone. */
public final class PlayersScreen extends RailScreen {
   private static final Scroll friends = new Scroll();

   @Override
   String page() {
      return "Friends";
   }

   private PlayerEntity here(String name) {
      if (client.world == null) return null;
      for (PlayerEntity player : client.world.getPlayers()) {
         if (player != client.player && player.getName().getString().equalsIgnoreCase(name)) return player;
      }
      return null;
   }

   private void add() {
      if (search.isBlank()) {
         typingSearch = true;
         return;
      }
      String name = search.trim();
      PlayerEntity player = here(name);
      if (player != null) FriendManager.updateStateForUUID4(player.getUuid(), player.getName().getString());
      else FriendManager.updateState2(name);
      search = "";
   }

   @Override
   void body() {
      List<String> names = new ArrayList<>();
      for (FriendEntry friend : FriendManager.getFriendEntryByString().values()) names.add(friend.getName());
      heading("Friends", names.size() + (names.size() == 1 ? " player" : " players"));

      input(81, 66, 338, 0xf067, "Player name");
      button(427, 67, 81, 24, "Add", 0, 1, this::add);

      beginScroll(81, 102, 427, 240, friends);
      for (int i = 0; i < names.size(); i++) {
         String name = names.get(i);
         float y = 102 + i * 46 - friends.offset;
         if (y + 40 < 102 || y > 342) continue;
         card(81, y, 427, 40, false);
         round(89, y + 8, 26, 26, 8, 0xFF2A2A33);
         String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
         bold(initial, 102 - boldWidth(initial, 11) / 2, y + 14, 11, WHITE);
         label(name, 123, y + 8, 10, WHITE);
         PlayerEntity player = here(name);
         label(player == null ? "Not in this world" : "Nearby · " + Math.round(client.player.distanceTo(player)) + " blocks",
               123, y + 22, 7.5F, FAINT);
         box(474, y + 9, 24, 24, 99, over(474, y + 9, 24, 24) ? 0xFF1C1C22 : 0xFF121216, 0xFF2A2A32);
         glyph(0xf00d, 481, y + 16, 10, 0xFF90909A);
         hit(472, y + 7, 28, 28, () -> FriendManager.updateState(name));
      }
      endScroll();
      friends.clamp(names.size() * 46 - 6, 240);
      if (names.isEmpty()) label("No friends yet: type a name and tap Add", 85, 110, 8.5F, FAINT);

      side(522, 58, 252, 281);
      glyph(0xf3ed, 626, 92, 44, WHITE);
      centred("Friends are left alone", 648, 150, 11, true, WHITE);
      centred("Aim and combat modules never", 648, 170, 8, false, MUTED);
      centred("target anyone on this list.", 648, 182, 8, false, MUTED);
      round(532, 214, 232, 26, 9, 0xFF15151A);
      label("Highlight friends in game", 542, 221, 8.5F, 0xFFC4C4CA);
      pip(731, 220.5F, GuiState.get().highlightFriends);
      hit(532, 214, 232, 26, () -> GuiState.get().highlightFriends = !GuiState.get().highlightFriends);
   }

   private void centred(String text, float x, float top, float px, boolean heavy, int color) {
      if (heavy) bold(text, x - boldWidth(text, px) / 2, top, px, color);
      else label(text, x - labelWidth(text, px) / 2, top, px, color);
   }
}
