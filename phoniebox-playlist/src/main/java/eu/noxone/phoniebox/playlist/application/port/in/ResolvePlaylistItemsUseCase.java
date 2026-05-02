package eu.noxone.phoniebox.playlist.application.port.in;

import java.util.List;
import java.util.UUID;

/**
 * Resolves a playlist into a flat ordered list of leaf files, expanding any nested PLAYLIST
 * references recursively (up to depth 4). The result contains only MEDIA_FILE and DIRECTORY_FILE
 * items — no PLAYLIST items appear in the output.
 */
public interface ResolvePlaylistItemsUseCase {

  List<ResolvedPlaylistItem> resolve(UUID playlistId);
}
