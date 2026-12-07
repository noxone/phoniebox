package eu.noxone.phoniebox.playlist.application.service;

import eu.noxone.phoniebox.playlist.application.port.in.AddPlaylistItemCommand;
import eu.noxone.phoniebox.playlist.application.port.in.AddPlaylistItemUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.CreatePlaylistCommand;
import eu.noxone.phoniebox.playlist.application.port.in.CreatePlaylistUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.DeletePlaylistUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.GetDirectoryPlaylistItemsUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.GetPlaylistItemsUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.GetPlaylistUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.ListPlaylistsUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.RemovePlaylistItemUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.ReorderPlaylistItemsUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.ResolvePlaylistItemsUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.ResolvedPlaylistItem;
import eu.noxone.phoniebox.playlist.application.port.in.UpdatePlaylistCommand;
import eu.noxone.phoniebox.playlist.application.port.in.UpdatePlaylistUseCase;
import eu.noxone.phoniebox.playlist.application.port.out.DirectoryScannerPort;
import eu.noxone.phoniebox.playlist.application.port.out.MediaFileInfo;
import eu.noxone.phoniebox.playlist.application.port.out.MediaFileInfoPort;
import eu.noxone.phoniebox.playlist.application.port.out.PlaylistItemRepository;
import eu.noxone.phoniebox.playlist.application.port.out.PlaylistRepository;
import eu.noxone.phoniebox.playlist.application.port.out.ScannedFile;
import eu.noxone.phoniebox.playlist.domain.model.playlist.ItemType;
import eu.noxone.phoniebox.playlist.domain.model.playlist.MediaFileReference;
import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistId;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItem;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItemId;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistName;
import eu.noxone.phoniebox.playlist.domain.model.playlist.SortDirection;
import eu.noxone.phoniebox.playlist.domain.model.playlist.SortField;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@ApplicationScoped
public class PlaylistApplicationService
    implements CreatePlaylistUseCase,
        UpdatePlaylistUseCase,
        GetPlaylistUseCase,
        ListPlaylistsUseCase,
        DeletePlaylistUseCase,
        AddPlaylistItemUseCase,
        RemovePlaylistItemUseCase,
        ReorderPlaylistItemsUseCase,
        GetPlaylistItemsUseCase,
        GetDirectoryPlaylistItemsUseCase,
        ResolvePlaylistItemsUseCase {

  private final PlaylistRepository playlistRepository;
  private final PlaylistItemRepository itemRepository;
  private final MediaFileInfoPort mediaFileInfoPort;
  private final DirectoryScannerPort directoryScannerPort;

  @Inject
  public PlaylistApplicationService(
      final PlaylistRepository playlistRepository,
      final PlaylistItemRepository itemRepository,
      final MediaFileInfoPort mediaFileInfoPort,
      final DirectoryScannerPort directoryScannerPort) {
    this.playlistRepository = playlistRepository;
    this.itemRepository = itemRepository;
    this.mediaFileInfoPort = mediaFileInfoPort;
    this.directoryScannerPort = directoryScannerPort;
  }

  // ── Playlist CRUD ─────────────────────────────────────────────────────────

  @Override
  @Transactional
  public Playlist create(final CreatePlaylistCommand command) {
    Playlist playlist =
        Playlist.createModifiable(
            PlaylistName.of(command.name()),
            SortField.of(command.sortField()),
            SortDirection.of(command.sortDirection()));
    playlistRepository.save(playlist);
    return playlist;
  }

  @Override
  @Transactional
  public Optional<Playlist> update(final UpdatePlaylistCommand command) {
    return playlistRepository
        .findById(PlaylistId.of(command.id()))
        .map(
            playlist -> {
              playlist.rename(PlaylistName.of(command.name()));
              playlist.updateSortConfig(
                  SortField.of(command.sortField()), SortDirection.of(command.sortDirection()));
              return playlist;
            });
  }

  @Override
  public Optional<Playlist> findById(final UUID id) {
    return playlistRepository.findById(PlaylistId.of(id));
  }

  @Override
  public List<Playlist> listAll() {
    return playlistRepository.findAll();
  }

  @Override
  @Transactional
  public boolean delete(final UUID id) {
    PlaylistId playlistId = PlaylistId.of(id);
    Playlist playlist = playlistRepository.findById(playlistId).orElse(null);
    if (playlist == null) {
      return false;
    }
    if (!playlist.isModifiable()) {
      throw new IllegalStateException(
          "Cannot delete directory-based playlist directly. Delete the directory source instead.");
    }
    itemRepository.deleteByPlaylistId(playlistId);
    return playlistRepository.deleteById(playlistId);
  }

  // ── Item management ───────────────────────────────────────────────────────

  @Override
  @Transactional
  public PlaylistItem addItem(final AddPlaylistItemCommand command) {
    PlaylistId playlistId = PlaylistId.of(command.playlistId());
    Playlist playlist =
        playlistRepository
            .findById(playlistId)
            .orElseThrow(
                () -> new IllegalArgumentException("Playlist not found: " + command.playlistId()));

    if (!playlist.isModifiable()) {
      throw new IllegalStateException("Cannot add items to a directory-based playlist.");
    }

    ItemType itemType = ItemType.of(command.itemType());
    List<PlaylistItem> existing = itemRepository.findByPlaylistId(playlistId);
    int nextPosition = existing.size();

    PlaylistItem item;
    if (ItemType.MEDIA_FILE.equals(itemType)) {
      Objects.requireNonNull(command.mediaFileId(), "mediaFileId is required for MEDIA_FILE items");
      item =
          PlaylistItem.forMediaFile(
              playlistId, nextPosition, MediaFileReference.of(command.mediaFileId()));
    } else {
      Objects.requireNonNull(
          command.includedPlaylistId(), "includedPlaylistId is required for PLAYLIST items");
      PlaylistId included = PlaylistId.of(command.includedPlaylistId());

      if (wouldCreateCircle(included, playlistId)) {
        throw new IllegalArgumentException(
            "Adding this playlist would create a circular reference.");
      }
      item = PlaylistItem.forPlaylist(playlistId, nextPosition, included);
    }

    itemRepository.save(item);
    return item;
  }

  @Override
  @Transactional
  public boolean removeItem(final UUID playlistId, final UUID itemId) {
    PlaylistItemId id = PlaylistItemId.of(itemId);
    Optional<PlaylistItem> item = itemRepository.findById(id);
    if (item.isEmpty() || !item.get().getPlaylistId().equals(PlaylistId.of(playlistId))) {
      return false;
    }
    boolean deleted = itemRepository.deleteById(id);
    if (deleted) {
      compactPositions(PlaylistId.of(playlistId));
    }
    return deleted;
  }

  @Override
  @Transactional
  public void reorder(final UUID playlistId, final List<UUID> orderedItemIds) {
    PlaylistId pid = PlaylistId.of(playlistId);
    List<PlaylistItem> items = itemRepository.findByPlaylistId(pid);

    Map<PlaylistItemId, PlaylistItem> byId =
        items.stream().collect(Collectors.toMap(PlaylistItem::getId, i -> i));

    List<PlaylistItem> reordered = new ArrayList<>();
    for (int i = 0; i < orderedItemIds.size(); i++) {
      PlaylistItemId itemId = PlaylistItemId.of(orderedItemIds.get(i));
      PlaylistItem item = byId.get(itemId);
      if (item == null) {
        throw new IllegalArgumentException("Item not found in playlist: " + orderedItemIds.get(i));
      }
      item.setPosition(i);
      reordered.add(item);
    }
    itemRepository.saveAll(reordered);
  }

  // ── Item retrieval ────────────────────────────────────────────────────────

  @Override
  public List<PlaylistItem> getItems(final UUID playlistId) {
    Playlist playlist =
        playlistRepository
            .findById(PlaylistId.of(playlistId))
            .orElseThrow(() -> new IllegalArgumentException("Playlist not found: " + playlistId));

    if (!playlist.isModifiable()) {
      throw new IllegalStateException("Use getDirectoryItems() for directory-based playlists.");
    }

    List<PlaylistItem> items = itemRepository.findByPlaylistId(PlaylistId.of(playlistId));
    return applySorting(items, playlist.getSortField(), playlist.getSortDirection());
  }

  @Override
  public List<MediaFileInfo> resolveMediaFileInfos(final List<PlaylistItem> items) {
    Set<UUID> mediaFileIds =
        items.stream()
            .filter(i -> ItemType.MEDIA_FILE.equals(i.getItemType()))
            .map(i -> i.getMediaFileId().toUUID())
            .collect(Collectors.toSet());
    if (mediaFileIds.isEmpty()) {
      return List.of();
    }
    return new ArrayList<>(mediaFileInfoPort.findByIds(mediaFileIds).values());
  }

  @Override
  public List<ScannedFile> getDirectoryItems(final UUID playlistId) {
    Playlist playlist =
        playlistRepository
            .findById(PlaylistId.of(playlistId))
            .orElseThrow(() -> new IllegalArgumentException("Playlist not found: " + playlistId));

    if (playlist.isModifiable()) {
      throw new IllegalStateException("Use getItems() for modifiable playlists.");
    }

    Path dir = Path.of(playlist.getSourcePath().getValue());
    List<ScannedFile> files = directoryScannerPort.scan(dir, false);
    return sortScannedFiles(files, playlist.getSortField(), playlist.getSortDirection());
  }

  // ── Flat resolution ───────────────────────────────────────────────────────

  @Override
  public List<ResolvedPlaylistItem> resolve(final UUID playlistId) {
    Playlist playlist = playlistRepository.findById(PlaylistId.of(playlistId)).orElse(null);
    if (playlist == null) return List.of();

    if (!playlist.isModifiable()) {
      Path dir = Path.of(playlist.getSourcePath().getValue());
      List<ScannedFile> files;
      try {
        files = directoryScannerPort.scan(dir, false);
      } catch (Exception e) {
        return List.of();
      }
      files = sortScannedFiles(files, playlist.getSortField(), playlist.getSortDirection());
      final List<ScannedFile> sortedFiles = files;
      return java.util.stream.IntStream.range(0, sortedFiles.size())
          .mapToObj(
              i ->
                  new ResolvedPlaylistItem(
                      "DIRECTORY_FILE",
                      null,
                      sortedFiles.get(i).fileName(),
                      null,
                      null,
                      null,
                      null,
                      i))
          .toList();
    }

    List<PlaylistItem> items = itemRepository.findByPlaylistId(PlaylistId.of(playlistId));
    items = applySorting(items, playlist.getSortField(), playlist.getSortDirection());

    Set<UUID> mediaIds =
        items.stream()
            .filter(i -> ItemType.MEDIA_FILE.equals(i.getItemType()) && i.getMediaFileId() != null)
            .map(i -> i.getMediaFileId().toUUID())
            .collect(Collectors.toSet());
    Map<UUID, MediaFileInfo> infoMap =
        mediaIds.isEmpty() ? Map.of() : mediaFileInfoPort.findByIds(mediaIds);

    List<ResolvedPlaylistItem> result = new ArrayList<>();
    for (int i = 0; i < items.size(); i++) {
      PlaylistItem item = items.get(i);
      if (ItemType.MEDIA_FILE.equals(item.getItemType()) && item.getMediaFileId() != null) {
        UUID id = item.getMediaFileId().toUUID();
        MediaFileInfo info = infoMap.get(id);
        result.add(
            new ResolvedPlaylistItem(
                "MEDIA_FILE",
                id,
                info != null ? info.fileName() : id.toString(),
                info != null ? info.trackTitle() : null,
                info != null ? info.trackArtist() : null,
                info != null ? info.durationSeconds() : null,
                null,
                i));
      } else if (ItemType.PLAYLIST.equals(item.getItemType())
          && item.getIncludedPlaylistId() != null) {
        UUID nestedId = item.getIncludedPlaylistId().getValue();
        String nestedName =
            playlistRepository
                .findById(PlaylistId.of(nestedId))
                .map(p -> p.getName().getValue())
                .orElse(null);
        for (ResolvedPlaylistItem nested : resolveRecursive(nestedId, 1, nestedName)) {
          result.add(
              new ResolvedPlaylistItem(
                  nested.itemType(),
                  nested.mediaFileId(),
                  nested.fileName(),
                  nested.trackTitle(),
                  nested.trackArtist(),
                  nested.durationSeconds(),
                  nested.sourcePlaylistName(),
                  i));
        }
      }
    }
    return result;
  }

  private List<ResolvedPlaylistItem> resolveRecursive(
      final UUID playlistId, final int depth, final String sourcePlaylistName) {
    if (depth > 4) return List.of();

    Playlist playlist = playlistRepository.findById(PlaylistId.of(playlistId)).orElse(null);
    if (playlist == null) return List.of();

    if (!playlist.isModifiable()) {
      Path dir = Path.of(playlist.getSourcePath().getValue());
      List<ScannedFile> files;
      try {
        files = directoryScannerPort.scan(dir, false);
      } catch (Exception e) {
        return List.of();
      }
      files = sortScannedFiles(files, playlist.getSortField(), playlist.getSortDirection());
      return files.stream()
          .map(
              f ->
                  new ResolvedPlaylistItem(
                      "DIRECTORY_FILE",
                      null,
                      f.fileName(),
                      null,
                      null,
                      null,
                      sourcePlaylistName,
                      -1))
          .toList();
    }

    List<PlaylistItem> items = itemRepository.findByPlaylistId(PlaylistId.of(playlistId));
    items = applySorting(items, playlist.getSortField(), playlist.getSortDirection());

    Set<UUID> mediaIds =
        items.stream()
            .filter(i -> ItemType.MEDIA_FILE.equals(i.getItemType()) && i.getMediaFileId() != null)
            .map(i -> i.getMediaFileId().toUUID())
            .collect(Collectors.toSet());
    Map<UUID, MediaFileInfo> infoMap =
        mediaIds.isEmpty() ? Map.of() : mediaFileInfoPort.findByIds(mediaIds);

    return items.stream()
        .flatMap(
            item -> {
              if (ItemType.MEDIA_FILE.equals(item.getItemType()) && item.getMediaFileId() != null) {
                UUID id = item.getMediaFileId().toUUID();
                MediaFileInfo info = infoMap.get(id);
                return Stream.of(
                    new ResolvedPlaylistItem(
                        "MEDIA_FILE",
                        id,
                        info != null ? info.fileName() : id.toString(),
                        info != null ? info.trackTitle() : null,
                        info != null ? info.trackArtist() : null,
                        info != null ? info.durationSeconds() : null,
                        sourcePlaylistName,
                        -1));
              } else if (ItemType.PLAYLIST.equals(item.getItemType())
                  && item.getIncludedPlaylistId() != null) {
                UUID nestedId = item.getIncludedPlaylistId().getValue();
                String nestedName =
                    playlistRepository
                        .findById(PlaylistId.of(nestedId))
                        .map(p -> p.getName().getValue())
                        .orElse(null);
                return resolveRecursive(nestedId, depth + 1, nestedName).stream();
              }
              return Stream.empty();
            })
        .toList();
  }

  // ── Helpers ───────────────────────────────────────────────────────────────

  /**
   * Checks whether adding {@code toAdd} as an item in {@code target} would create a cycle. A cycle
   * exists if {@code target} is reachable from {@code toAdd} (directly or transitively).
   */
  boolean wouldCreateCircle(final PlaylistId toAdd, final PlaylistId target) {
    if (toAdd.equals(target)) return true;

    Set<PlaylistId> visited = new HashSet<>();
    Queue<PlaylistId> queue = new ArrayDeque<>();
    queue.add(toAdd);

    while (!queue.isEmpty()) {
      PlaylistId current = queue.poll();
      if (visited.contains(current)) continue;
      visited.add(current);

      for (PlaylistId included : itemRepository.findDirectlyIncludedPlaylistIds(current)) {
        if (included.equals(target)) return true;
        if (!visited.contains(included)) queue.add(included);
      }
    }
    return false;
  }

  private void compactPositions(final PlaylistId playlistId) {
    List<PlaylistItem> remaining = itemRepository.findByPlaylistId(playlistId);
    for (int i = 0; i < remaining.size(); i++) {
      remaining.get(i).setPosition(i);
    }
    itemRepository.saveAll(remaining);
  }

  private List<PlaylistItem> applySorting(
      final List<PlaylistItem> items,
      final SortField sortField,
      final SortDirection sortDirection) {
    if (SortField.DEFAULT.equals(sortField)) {
      return items; // already ordered by position from repository
    }

    Set<UUID> mediaIds =
        items.stream()
            .filter(i -> ItemType.MEDIA_FILE.equals(i.getItemType()))
            .map(i -> i.getMediaFileId().toUUID())
            .collect(Collectors.toSet());
    Map<UUID, MediaFileInfo> infos =
        mediaIds.isEmpty() ? Map.of() : mediaFileInfoPort.findByIds(mediaIds);

    Comparator<PlaylistItem> comparator = buildComparator(sortField, infos);
    if (SortDirection.DESC.equals(sortDirection)) {
      comparator = comparator.reversed();
    }
    return items.stream().sorted(comparator).toList();
  }

  private Comparator<PlaylistItem> buildComparator(
      final SortField sortField, final Map<UUID, MediaFileInfo> infos) {
    return switch (sortField.getValue()) {
      case "DATE" ->
          Comparator.comparing(
              i -> {
                if (!ItemType.MEDIA_FILE.equals(i.getItemType())) return null;
                MediaFileInfo info = infos.get(i.getMediaFileId().toUUID());
                return info != null ? info.uploadedAt() : null;
              },
              Comparator.nullsLast(Comparator.naturalOrder()));
      case "TITLE" ->
          Comparator.comparing(
              i -> {
                if (!ItemType.MEDIA_FILE.equals(i.getItemType())) return null;
                MediaFileInfo info = infos.get(i.getMediaFileId().toUUID());
                return info != null ? info.trackTitle() : null;
              },
              Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
      case "ARTIST" ->
          Comparator.comparing(
              i -> {
                if (!ItemType.MEDIA_FILE.equals(i.getItemType())) return null;
                MediaFileInfo info = infos.get(i.getMediaFileId().toUUID());
                return info != null ? info.trackArtist() : null;
              },
              Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
      case "ALBUM" ->
          Comparator.comparing(
              i -> {
                if (!ItemType.MEDIA_FILE.equals(i.getItemType())) return null;
                MediaFileInfo info = infos.get(i.getMediaFileId().toUUID());
                return info != null ? info.trackAlbum() : null;
              },
              Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
      case "SIZE" ->
          Comparator.comparing(
              i -> {
                if (!ItemType.MEDIA_FILE.equals(i.getItemType())) return null;
                MediaFileInfo info = infos.get(i.getMediaFileId().toUUID());
                return info != null ? info.sizeInBytes() : null;
              },
              Comparator.nullsLast(Comparator.naturalOrder()));
      case "LENGTH" ->
          Comparator.comparing(
              i -> {
                if (!ItemType.MEDIA_FILE.equals(i.getItemType())) return null;
                MediaFileInfo info = infos.get(i.getMediaFileId().toUUID());
                return info != null ? info.durationSeconds() : null;
              },
              Comparator.nullsLast(Comparator.naturalOrder()));
      default -> Comparator.comparingInt(i -> i.getPosition().getValue());
    };
  }

  private List<ScannedFile> sortScannedFiles(
      final List<ScannedFile> files, final SortField sortField, final SortDirection sortDirection) {
    Comparator<ScannedFile> comparator =
        switch (sortField.getValue()) {
          case "SIZE" -> Comparator.comparingLong(ScannedFile::sizeInBytes);
          default -> Comparator.comparing(ScannedFile::fileName, String.CASE_INSENSITIVE_ORDER);
        };
    if (SortDirection.DESC.equals(sortDirection)) {
      comparator = comparator.reversed();
    }
    return files.stream().sorted(comparator).toList();
  }
}
