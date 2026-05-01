package eu.noxone.phoniebox.playlist.application.port.in;

import eu.noxone.phoniebox.playlist.application.port.out.ScannedFile;
import java.util.List;
import java.util.UUID;

public interface GetDirectoryPlaylistItemsUseCase {

  /**
   * Scans the directory configured for the given directory-based playlist and returns the files.
   */
  List<ScannedFile> getDirectoryItems(UUID playlistId);
}
