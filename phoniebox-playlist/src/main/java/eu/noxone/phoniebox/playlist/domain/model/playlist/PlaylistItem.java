package eu.noxone.phoniebox.playlist.domain.model.playlist;

import eu.noxone.phoniebox.shared.domain.DefaultDomainEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;

@Entity
@Table(name = "playlist_items")
public class PlaylistItem extends DefaultDomainEntity<PlaylistItemId> {

  @Id
  @Column(name = "id", nullable = false, updatable = false)
  private PlaylistItemId id;

  @Column(name = "playlist_id", nullable = false, updatable = false)
  private PlaylistId playlistId;

  @Column(name = "position", nullable = false)
  private ItemPosition position;

  @Column(name = "item_type", nullable = false, updatable = false)
  private ItemType itemType;

  /** Non-null when {@link #itemType} is {@link ItemType#MEDIA_FILE}. */
  @Column(name = "media_file_id")
  private MediaFileReference mediaFileId;

  /** Non-null when {@link #itemType} is {@link ItemType#PLAYLIST}. */
  @Column(name = "included_playlist_id")
  private PlaylistId includedPlaylistId;

  protected PlaylistItem() {}

  private PlaylistItem(
      final PlaylistItemId id,
      final PlaylistId playlistId,
      final ItemPosition position,
      final ItemType itemType,
      final MediaFileReference mediaFileId,
      final PlaylistId includedPlaylistId) {
    this.id = Objects.requireNonNull(id);
    this.playlistId = Objects.requireNonNull(playlistId);
    this.position = Objects.requireNonNull(position);
    this.itemType = Objects.requireNonNull(itemType);
    this.mediaFileId = mediaFileId;
    this.includedPlaylistId = includedPlaylistId;
  }

  public static PlaylistItem forMediaFile(
      final PlaylistId playlistId, final int position, final MediaFileReference mediaFileId) {
    return new PlaylistItem(
        PlaylistItemId.newId(),
        playlistId,
        ItemPosition.of(position),
        ItemType.MEDIA_FILE,
        Objects.requireNonNull(mediaFileId),
        null);
  }

  public static PlaylistItem forPlaylist(
      final PlaylistId playlistId, final int position, final PlaylistId includedPlaylistId) {
    return new PlaylistItem(
        PlaylistItemId.newId(),
        playlistId,
        ItemPosition.of(position),
        ItemType.PLAYLIST,
        null,
        Objects.requireNonNull(includedPlaylistId));
  }

  public void setPosition(final int position) {
    this.position = ItemPosition.of(position);
  }

  @Override
  public PlaylistItemId getId() {
    return id;
  }

  public PlaylistId getPlaylistId() {
    return playlistId;
  }

  public ItemPosition getPosition() {
    return position;
  }

  public ItemType getItemType() {
    return itemType;
  }

  public MediaFileReference getMediaFileId() {
    return mediaFileId;
  }

  public PlaylistId getIncludedPlaylistId() {
    return includedPlaylistId;
  }
}
