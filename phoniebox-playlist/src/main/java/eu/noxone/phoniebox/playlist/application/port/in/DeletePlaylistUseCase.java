package eu.noxone.phoniebox.playlist.application.port.in;

import java.util.UUID;

public interface DeletePlaylistUseCase {

  /** Deletes a modifiable playlist and all its items. Returns false if not found. */
  boolean delete(UUID id);
}
