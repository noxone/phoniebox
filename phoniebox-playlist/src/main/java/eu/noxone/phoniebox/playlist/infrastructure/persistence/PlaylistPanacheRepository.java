package eu.noxone.phoniebox.playlist.infrastructure.persistence;

import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySourceId;
import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistId;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

@ApplicationScoped
public class PlaylistPanacheRepository implements PanacheRepositoryBase<Playlist, PlaylistId> {

  public List<Playlist> findBySourceId(final DirectorySourceId sourceId) {
    return find("sourceId = ?1", sourceId).list();
  }

  public long deleteBySourceId(final DirectorySourceId sourceId) {
    return delete("sourceId = ?1", sourceId);
  }
}
