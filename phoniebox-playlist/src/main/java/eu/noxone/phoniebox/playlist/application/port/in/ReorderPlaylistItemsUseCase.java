package eu.noxone.phoniebox.playlist.application.port.in;

import java.util.List;
import java.util.UUID;

public interface ReorderPlaylistItemsUseCase {

  /**
   * Reorders items in a modifiable playlist. {@code orderedItemIds} must contain every existing
   * item ID; the new positions are assigned from 0 in the order provided.
   */
  void reorder(UUID playlistId, List<UUID> orderedItemIds);
}
