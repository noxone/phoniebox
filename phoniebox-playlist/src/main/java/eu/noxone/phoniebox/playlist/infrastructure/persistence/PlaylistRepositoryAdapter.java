package eu.noxone.phoniebox.playlist.infrastructure.persistence;

import eu.noxone.phoniebox.playlist.application.port.out.PlaylistRepository;
import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySourceId;
import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistId;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class PlaylistRepositoryAdapter implements PlaylistRepository {

  private final PlaylistPanacheRepository panache;

  @Inject
  public PlaylistRepositoryAdapter(final PlaylistPanacheRepository panache) {
    this.panache = panache;
  }

  @Override
  public void save(final Playlist playlist) {
    panache.persist(playlist);
  }

  @Override
  public Optional<Playlist> findById(final PlaylistId id) {
    return panache.findByIdOptional(id);
  }

  @Override
  public List<Playlist> findAll() {
    return panache.findAll().list();
  }

  @Override
  public List<Playlist> findBySourceId(final DirectorySourceId sourceId) {
    return panache.findBySourceId(sourceId);
  }

  @Override
  public boolean deleteById(final PlaylistId id) {
    return panache.deleteById(id);
  }

  @Override
  public void deleteBySourceId(final DirectorySourceId sourceId) {
    panache.deleteBySourceId(sourceId);
  }
}
