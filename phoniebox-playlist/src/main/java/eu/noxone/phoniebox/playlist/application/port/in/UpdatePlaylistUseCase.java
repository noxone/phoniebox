package eu.noxone.phoniebox.playlist.application.port.in;

import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
import java.util.Optional;

public interface UpdatePlaylistUseCase {

  Optional<Playlist> update(UpdatePlaylistCommand command);
}
