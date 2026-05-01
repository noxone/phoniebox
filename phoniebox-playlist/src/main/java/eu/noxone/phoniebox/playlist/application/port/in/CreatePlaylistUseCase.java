package eu.noxone.phoniebox.playlist.application.port.in;

import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;

public interface CreatePlaylistUseCase {

  Playlist create(CreatePlaylistCommand command);
}
