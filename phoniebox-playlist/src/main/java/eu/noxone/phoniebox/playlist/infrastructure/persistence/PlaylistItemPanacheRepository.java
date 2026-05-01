package eu.noxone.phoniebox.playlist.infrastructure.persistence;

import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistId;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItem;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItemId;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

@ApplicationScoped
public class PlaylistItemPanacheRepository
    implements PanacheRepositoryBase<PlaylistItem, PlaylistItemId> {

  public List<PlaylistItem> findByPlaylistId(final PlaylistId playlistId) {
    return find("playlistId = ?1 order by position asc", playlistId).list();
  }

  public long deleteByPlaylistId(final PlaylistId playlistId) {
    return delete("playlistId = ?1", playlistId);
  }
}
