package eu.noxone.phoniebox.playlist.application.port.in;

import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
import java.util.List;

public interface ListPlaylistsUseCase {

  List<Playlist> listAll();
}
