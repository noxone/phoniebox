package eu.noxone.phoniebox.playlist.application.port.out;

import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySourceId;
import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistId;
import java.util.List;
import java.util.Optional;

public interface PlaylistRepository {

  void save(Playlist playlist);

  Optional<Playlist> findById(PlaylistId id);

  List<Playlist> findAll();

  List<Playlist> findBySourceId(DirectorySourceId sourceId);

  boolean deleteById(PlaylistId id);

  void deleteBySourceId(DirectorySourceId sourceId);
}
