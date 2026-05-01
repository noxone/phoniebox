package eu.noxone.phoniebox.playlist.domain.model.playlist;

import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySourceId;
import eu.noxone.phoniebox.playlist.domain.model.directorysource.SourcePath;
import eu.noxone.phoniebox.shared.domain.DefaultDomainEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;

@Entity
@Table(name = "playlists")
public class Playlist extends DefaultDomainEntity<PlaylistId> {

  @Id
  @Column(name = "id", nullable = false, updatable = false)
  private PlaylistId id;

  @Column(name = "name", nullable = false)
  private PlaylistName name;

  @Column(name = "type", nullable = false, updatable = false)
  private PlaylistType type;

  @Column(name = "sort_field", nullable = false)
  private SortField sortField;

  @Column(name = "sort_direction", nullable = false)
  private SortDirection sortDirection;

  /** Non-null only for {@link PlaylistType#DIRECTORY_BASED} playlists. */
  @Column(name = "source_id")
  private DirectorySourceId sourceId;

  /** Specific subdirectory path; non-null only for MULTI_PLAYLIST mode directory playlists. */
  @Column(name = "source_path")
  private SourcePath sourcePath;

  protected Playlist() {}

  private Playlist(
      final PlaylistId id,
      final PlaylistName name,
      final PlaylistType type,
      final SortField sortField,
      final SortDirection sortDirection,
      final DirectorySourceId sourceId,
      final SourcePath sourcePath) {
    this.id = Objects.requireNonNull(id);
    this.name = Objects.requireNonNull(name);
    this.type = Objects.requireNonNull(type);
    this.sortField = Objects.requireNonNull(sortField);
    this.sortDirection = Objects.requireNonNull(sortDirection);
    this.sourceId = sourceId;
    this.sourcePath = sourcePath;
  }

  public static Playlist createModifiable(
      final PlaylistName name, final SortField sortField, final SortDirection sortDirection) {
    return new Playlist(
        PlaylistId.newId(), name, PlaylistType.MODIFIABLE, sortField, sortDirection, null, null);
  }

  public static Playlist createDirectoryBased(
      final PlaylistName name,
      final DirectorySourceId sourceId,
      final SourcePath sourcePath,
      final SortField sortField,
      final SortDirection sortDirection) {
    return new Playlist(
        PlaylistId.newId(),
        name,
        PlaylistType.DIRECTORY_BASED,
        sortField,
        sortDirection,
        Objects.requireNonNull(sourceId),
        sourcePath);
  }

  public void rename(final PlaylistName name) {
    this.name = Objects.requireNonNull(name);
  }

  public void updateSortConfig(final SortField sortField, final SortDirection sortDirection) {
    this.sortField = Objects.requireNonNull(sortField);
    this.sortDirection = Objects.requireNonNull(sortDirection);
  }

  public boolean isModifiable() {
    return PlaylistType.MODIFIABLE.equals(type);
  }

  @Override
  public PlaylistId getId() {
    return id;
  }

  public PlaylistName getName() {
    return name;
  }

  public PlaylistType getType() {
    return type;
  }

  public SortField getSortField() {
    return sortField;
  }

  public SortDirection getSortDirection() {
    return sortDirection;
  }

  public DirectorySourceId getSourceId() {
    return sourceId;
  }

  public SourcePath getSourcePath() {
    return sourcePath;
  }
}
