package cc.jtu;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.network.PlayerListEntry;

/** Friends, whom the combat modules leave alone. Add by name or from the players here. */
public final class PlayersScreen extends SheetScreen {
   private static final Scroll friends = new Scroll();
   private static final Scroll online = new Scroll();

   @Override
   String title() {
      return "Friends";
   }

   @Override
   void body(float x, float y, float w, float h) {
      float cw = (w - 10) / 2;
      field("Name to add", x, y, cw - 70);
      chip("Add", x + cw - 62, y, true, () -> {
         if (!search.isBlank()) FriendManager.updateState2(search.trim());
         search = "";
      });
      text("Players here", x + cw + 14, y + 12, MUTED);

      List<String> names = new ArrayList<>();
      for (FriendEntry friend : FriendManager.getFriendEntryByString().values()) names.add(friend.getName());
      float top = y + 32, view = h - 32;
      beginScroll(x, top, cw, view, friends);
      for (int i = 0; i < names.size(); i++) {
         String name = names.get(i);
         float cy = top + i * 31 - friends.offset;
         row(x, cy, cw);
         icon(0xf007, x + 16, cy + 14, WHITE);
         text(fit(name, cw - 120), x + 32, cy + 14, WHITE);
         chip("Remove", x + cw - 80, cy + 2, false, () -> FriendManager.updateState(name));
      }
      endScroll();
      friends.clamp(names.size() * 31, view);
      if (names.isEmpty()) text("No friends yet", x + 4, top + 14, FAINT);

      List<PlayerListEntry> players = new ArrayList<>();
      if (client.getNetworkHandler() != null && client.player != null) {
         for (PlayerListEntry entry : client.getNetworkHandler().getPlayerList()) {
            String name = entry.getProfile().name();
            if (!entry.getProfile().id().equals(client.player.getUuid()) && !FriendManager.checkCondition(name)) players.add(entry);
         }
      }
      float ox = x + cw + 10;
      beginScroll(ox, top, cw, view, online);
      for (int i = 0; i < players.size(); i++) {
         String name = players.get(i).getProfile().name();
         java.util.UUID id = players.get(i).getProfile().id();
         float cy = top + i * 31 - online.offset;
         row(ox, cy, cw);
         text(fit(name, cw - 90), ox + 12, cy + 14, WHITE);
         chip("Add", ox + cw - 56, cy + 2, false, () -> FriendManager.updateStateForUUID4(id, name));
      }
      endScroll();
      online.clamp(players.size() * 31, view);
      if (players.isEmpty()) text("Nobody else here", ox + 4, top + 14, FAINT);
   }
}
