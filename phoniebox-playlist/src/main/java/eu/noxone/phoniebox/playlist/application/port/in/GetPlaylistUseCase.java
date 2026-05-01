package eu.noxone.phoniebox.playlist.application.port.in;

import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
import java.util.Optional;
import java.util.UUID;

public interface GetPlaylistUseCase {

  Optional<Playlist> findById(UUID id);
}
