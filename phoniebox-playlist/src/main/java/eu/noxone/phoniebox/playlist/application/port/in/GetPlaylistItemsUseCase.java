package eu.noxone.phoniebox.playlist.application.port.in;

import eu.noxone.phoniebox.playlist.application.port.out.MediaFileInfo;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItem;
import java.util.List;
import java.util.UUID;

public interface GetPlaylistItemsUseCase {

  /** Returns items of a modifiable playlist (ordered by position). */
  List<PlaylistItem> getItems(UUID playlistId);

  /**
   * Returns media file info objects for all MEDIA_FILE items in the playlist, keyed by item id.
   * Used by the web layer to enrich the response.
   */
  List<MediaFileInfo> resolveMediaFileInfos(List<PlaylistItem> items);
}
