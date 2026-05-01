package eu.noxone.phoniebox.playlist.infrastructure.persistence;

import eu.noxone.phoniebox.playlist.application.port.out.DirectorySourceRepository;
import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySource;
import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySourceId;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class DirectorySourceRepositoryAdapter implements DirectorySourceRepository {

  private final DirectorySourcePanacheRepository panache;

  @Inject
  public DirectorySourceRepositoryAdapter(final DirectorySourcePanacheRepository panache) {
    this.panache = panache;
  }

  @Override
  public void save(final DirectorySource source) {
    panache.persist(source);
  }

  @Override
  public Optional<DirectorySource> findById(final DirectorySourceId id) {
    return panache.findByIdOptional(id);
  }

  @Override
  public List<DirectorySource> findAll() {
    return panache.findAll().list();
  }

  @Override
  public boolean deleteById(final DirectorySourceId id) {
    return panache.deleteById(id);
  }
}
