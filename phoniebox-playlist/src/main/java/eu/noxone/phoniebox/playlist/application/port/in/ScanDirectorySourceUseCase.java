package eu.noxone.phoniebox.playlist.application.port.in;

import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
import java.util.List;
import java.util.UUID;

public interface ScanDirectorySourceUseCase {

  /** Scans the configured directory and creates/updates directory-based playlists for it. */
  List<Playlist> scan(UUID sourceId);
}
