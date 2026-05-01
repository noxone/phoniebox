package eu.noxone.phoniebox.playlist.application.port.out;

import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistId;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItem;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItemId;
import java.util.List;
import java.util.Optional;

public interface PlaylistItemRepository {

  void save(PlaylistItem item);

  void saveAll(List<PlaylistItem> items);

  Optional<PlaylistItem> findById(PlaylistItemId id);

  List<PlaylistItem> findByPlaylistId(PlaylistId playlistId);

  /**
   * Returns the IDs of playlists directly referenced by items of the given playlist. Used for
   * circular-reference detection.
   */
  List<PlaylistId> findDirectlyIncludedPlaylistIds(PlaylistId playlistId);

  boolean deleteById(PlaylistItemId id);

  void deleteByPlaylistId(PlaylistId playlistId);
}
