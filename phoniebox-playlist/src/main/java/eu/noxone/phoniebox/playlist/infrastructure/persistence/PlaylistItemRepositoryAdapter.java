package eu.noxone.phoniebox.playlist.infrastructure.persistence;

import eu.noxone.phoniebox.playlist.application.port.out.PlaylistItemRepository;
import eu.noxone.phoniebox.playlist.domain.model.playlist.ItemType;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistId;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItem;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItemId;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@ApplicationScoped
public class PlaylistItemRepositoryAdapter implements PlaylistItemRepository {

  private final PlaylistItemPanacheRepository panache;

  @Inject
  public PlaylistItemRepositoryAdapter(final PlaylistItemPanacheRepository panache) {
    this.panache = panache;
  }

  @Override
  public void save(final PlaylistItem item) {
    panache.persist(item);
  }

  @Override
  public void saveAll(final List<PlaylistItem> items) {
    items.forEach(panache::persist);
  }

  @Override
  public Optional<PlaylistItem> findById(final PlaylistItemId id) {
    return panache.findByIdOptional(id);
  }

  @Override
  public List<PlaylistItem> findByPlaylistId(final PlaylistId playlistId) {
    return panache.findByPlaylistId(playlistId);
  }

  @Override
  public List<PlaylistId> findDirectlyIncludedPlaylistIds(final PlaylistId playlistId) {
    return panache.findByPlaylistId(playlistId).stream()
        .filter(item -> ItemType.PLAYLIST.equals(item.getItemType()))
        .map(PlaylistItem::getIncludedPlaylistId)
        .filter(Objects::nonNull)
        .toList();
  }

  @Override
  public boolean deleteById(final PlaylistItemId id) {
    return panache.deleteById(id);
  }

  @Override
  public void deleteByPlaylistId(final PlaylistId playlistId) {
    panache.deleteByPlaylistId(playlistId);
  }
}
