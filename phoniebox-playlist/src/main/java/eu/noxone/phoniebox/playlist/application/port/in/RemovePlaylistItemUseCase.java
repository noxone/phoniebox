package eu.noxone.phoniebox.playlist.application.port.in;

import java.util.UUID;

public interface RemovePlaylistItemUseCase {

  boolean removeItem(UUID playlistId, UUID itemId);
}
