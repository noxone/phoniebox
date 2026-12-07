package eu.noxone.phoniebox.playlist.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.noxone.phoniebox.playlist.application.port.in.AddPlaylistItemCommand;
import eu.noxone.phoniebox.playlist.application.port.in.CreatePlaylistCommand;
import eu.noxone.phoniebox.playlist.application.port.in.UpdatePlaylistCommand;
import eu.noxone.phoniebox.playlist.application.port.out.DirectoryScannerPort;
import eu.noxone.phoniebox.playlist.application.port.out.MediaFileInfo;
import eu.noxone.phoniebox.playlist.application.port.out.MediaFileInfoPort;
import eu.noxone.phoniebox.playlist.application.port.out.PlaylistItemRepository;
import eu.noxone.phoniebox.playlist.application.port.out.PlaylistRepository;
import eu.noxone.phoniebox.playlist.domain.model.playlist.ItemType;
import eu.noxone.phoniebox.playlist.domain.model.playlist.MediaFileReference;
import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistId;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItem;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistName;
import eu.noxone.phoniebox.playlist.domain.model.playlist.SortDirection;
import eu.noxone.phoniebox.playlist.domain.model.playlist.SortField;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PlaylistApplicationServiceTest {

  private PlaylistRepository playlistRepository;
  private PlaylistItemRepository itemRepository;
  private MediaFileInfoPort mediaFileInfoPort;
  private DirectoryScannerPort directoryScannerPort;
  private PlaylistApplicationService service;

  @BeforeEach
  void setUp() {
    playlistRepository = mock(PlaylistRepository.class);
    itemRepository = mock(PlaylistItemRepository.class);
    mediaFileInfoPort = mock(MediaFileInfoPort.class);
    directoryScannerPort = mock(DirectoryScannerPort.class);
    service =
        new PlaylistApplicationService(
            playlistRepository, itemRepository, mediaFileInfoPort, directoryScannerPort);
  }

  // ── Playlist creation ─────────────────────────────────────────────────────

  @Nested
  class CreatePlaylist {

    @Test
    void createsModifiablePlaylist() {
      Playlist result = service.create(new CreatePlaylistCommand("My Playlist", "DEFAULT", "ASC"));

      assertThat(result.getName().getValue()).isEqualTo("My Playlist");
      assertThat(result.getSortField().getValue()).isEqualTo("DEFAULT");
      assertThat(result.getSortDirection().getValue()).isEqualTo("ASC");
      assertThat(result.isModifiable()).isTrue();
      verify(playlistRepository).save(result);
    }
  }

  // ── Update playlist ───────────────────────────────────────────────────────

  @Nested
  class UpdatePlaylist {

    @Test
    void updatesExistingPlaylist() {
      Playlist playlist = modifiablePlaylist("Old Name");
      when(playlistRepository.findById(playlist.getId())).thenReturn(Optional.of(playlist));

      Optional<Playlist> result =
          service.update(
              new UpdatePlaylistCommand(playlist.getId().getValue(), "New Name", "TITLE", "DESC"));

      assertThat(result).isPresent();
      assertThat(result.get().getName().getValue()).isEqualTo("New Name");
      assertThat(result.get().getSortField().getValue()).isEqualTo("TITLE");
      assertThat(result.get().getSortDirection().getValue()).isEqualTo("DESC");
    }

    @Test
    void returnsEmptyWhenNotFound() {
      when(playlistRepository.findById(any())).thenReturn(Optional.empty());

      Optional<Playlist> result =
          service.update(new UpdatePlaylistCommand(UUID.randomUUID(), "X", "DEFAULT", "ASC"));

      assertThat(result).isEmpty();
    }
  }

  // ── Add items ─────────────────────────────────────────────────────────────

  @Nested
  class AddItem {

    @Test
    void addsMediaFileItem() {
      Playlist playlist = modifiablePlaylist("P");
      when(playlistRepository.findById(playlist.getId())).thenReturn(Optional.of(playlist));
      when(itemRepository.findByPlaylistId(playlist.getId())).thenReturn(List.of());

      UUID mediaFileId = UUID.randomUUID();
      PlaylistItem item =
          service.addItem(
              new AddPlaylistItemCommand(
                  playlist.getId().getValue(), "MEDIA_FILE", mediaFileId, null));

      assertThat(item.getItemType()).isEqualTo(ItemType.MEDIA_FILE);
      assertThat(item.getMediaFileId().toUUID()).isEqualTo(mediaFileId);
      assertThat(item.getPosition().getValue()).isEqualTo(0);
      verify(itemRepository).save(item);
    }

    @Test
    void addsPlaylistItem() {
      Playlist playlist = modifiablePlaylist("P");
      Playlist included = modifiablePlaylist("Q");
      when(playlistRepository.findById(playlist.getId())).thenReturn(Optional.of(playlist));
      when(itemRepository.findByPlaylistId(playlist.getId())).thenReturn(List.of());
      when(itemRepository.findDirectlyIncludedPlaylistIds(included.getId())).thenReturn(List.of());

      PlaylistItem item =
          service.addItem(
              new AddPlaylistItemCommand(
                  playlist.getId().getValue(), "PLAYLIST", null, included.getId().getValue()));

      assertThat(item.getItemType()).isEqualTo(ItemType.PLAYLIST);
      assertThat(item.getIncludedPlaylistId()).isEqualTo(included.getId());
      verify(itemRepository).save(item);
    }

    @Test
    void rejectsAddingToDirectoryBasedPlaylist() {
      Playlist playlist = directoryPlaylist("P");
      when(playlistRepository.findById(playlist.getId())).thenReturn(Optional.of(playlist));

      assertThatThrownBy(
              () ->
                  service.addItem(
                      new AddPlaylistItemCommand(
                          playlist.getId().getValue(), "MEDIA_FILE", UUID.randomUUID(), null)))
          .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsNonExistentPlaylist() {
      when(playlistRepository.findById(any())).thenReturn(Optional.empty());

      assertThatThrownBy(
              () ->
                  service.addItem(
                      new AddPlaylistItemCommand(
                          UUID.randomUUID(), "MEDIA_FILE", UUID.randomUUID(), null)))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  // ── Circular reference detection ──────────────────────────────────────────

  @Nested
  class CircularReferenceDetection {

    @Test
    void detectsSelfReference() {
      PlaylistId id = PlaylistId.newId();
      assertThat(service.wouldCreateCircle(id, id)).isTrue();
    }

    @Test
    void detectsDirectCircle() {
      // A → B, then add B → A (circle)
      PlaylistId a = PlaylistId.newId();
      PlaylistId b = PlaylistId.newId();
      when(itemRepository.findDirectlyIncludedPlaylistIds(a)).thenReturn(List.of(b));
      when(itemRepository.findDirectlyIncludedPlaylistIds(b)).thenReturn(List.of());

      // Adding A to B: check wouldCreateCircle(A, B)
      // traversal starts at A, finds B, which equals target B → circle!
      assertThat(service.wouldCreateCircle(a, b)).isTrue();
    }

    @Test
    void detectsIndirectCircle() {
      // A → B → C, then add A → C (would make C → A → B → C)
      PlaylistId a = PlaylistId.newId();
      PlaylistId b = PlaylistId.newId();
      PlaylistId c = PlaylistId.newId();

      when(itemRepository.findDirectlyIncludedPlaylistIds(a)).thenReturn(List.of(b));
      when(itemRepository.findDirectlyIncludedPlaylistIds(b)).thenReturn(List.of(c));
      when(itemRepository.findDirectlyIncludedPlaylistIds(c)).thenReturn(List.of());

      // Adding A to C: would C be reachable from A? Yes (A→B→C)
      assertThat(service.wouldCreateCircle(a, c)).isTrue();
    }

    @Test
    void allowsNonCircularAddition() {
      // A and B are independent, adding A to B is safe
      PlaylistId a = PlaylistId.newId();
      PlaylistId b = PlaylistId.newId();
      when(itemRepository.findDirectlyIncludedPlaylistIds(a)).thenReturn(List.of());

      assertThat(service.wouldCreateCircle(a, b)).isFalse();
    }

    @Test
    void allowsDeepNonCircularStructure() {
      // D → E → F, adding G to D is safe
      PlaylistId d = PlaylistId.newId();
      PlaylistId e = PlaylistId.newId();
      PlaylistId f = PlaylistId.newId();
      PlaylistId g = PlaylistId.newId();

      when(itemRepository.findDirectlyIncludedPlaylistIds(g)).thenReturn(List.of());

      assertThat(service.wouldCreateCircle(g, d)).isFalse();
    }

    @Test
    void rejectsAddingPlaylistThatWouldCircle() {
      Playlist outer = modifiablePlaylist("Outer");
      Playlist inner = modifiablePlaylist("Inner");
      // Inner already contains Outer
      when(playlistRepository.findById(inner.getId())).thenReturn(Optional.of(inner));
      when(itemRepository.findByPlaylistId(inner.getId())).thenReturn(List.of());
      when(itemRepository.findDirectlyIncludedPlaylistIds(inner.getId()))
          .thenReturn(List.of(outer.getId()));

      when(playlistRepository.findById(outer.getId())).thenReturn(Optional.of(outer));
      when(itemRepository.findByPlaylistId(outer.getId())).thenReturn(List.of());

      // Adding inner to outer would create: outer → inner → outer
      assertThatThrownBy(
              () ->
                  service.addItem(
                      new AddPlaylistItemCommand(
                          outer.getId().getValue(), "PLAYLIST", null, inner.getId().getValue())))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("circular");
    }

    @Test
    void rejectsAddingPlaylistToItself() {
      Playlist playlist = modifiablePlaylist("P");
      when(playlistRepository.findById(playlist.getId())).thenReturn(Optional.of(playlist));
      when(itemRepository.findByPlaylistId(playlist.getId())).thenReturn(List.of());

      assertThatThrownBy(
              () ->
                  service.addItem(
                      new AddPlaylistItemCommand(
                          playlist.getId().getValue(),
                          "PLAYLIST",
                          null,
                          playlist.getId().getValue())))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("circular");
    }
  }

  // ── Reorder items ─────────────────────────────────────────────────────────

  @Nested
  class ReorderItems {

    @Test
    void reordersItemsByProvidedOrder() {
      Playlist playlist = modifiablePlaylist("P");
      PlaylistItem item0 = mediaFileItem(playlist.getId(), 0);
      PlaylistItem item1 = mediaFileItem(playlist.getId(), 1);
      PlaylistItem item2 = mediaFileItem(playlist.getId(), 2);

      when(itemRepository.findByPlaylistId(playlist.getId()))
          .thenReturn(new ArrayList<>(List.of(item0, item1, item2)));

      service.reorder(
          playlist.getId().getValue(),
          List.of(item2.getId().getValue(), item0.getId().getValue(), item1.getId().getValue()));

      assertThat(item2.getPosition().getValue()).isEqualTo(0);
      assertThat(item0.getPosition().getValue()).isEqualTo(1);
      assertThat(item1.getPosition().getValue()).isEqualTo(2);
    }

    @Test
    void reordersItemsAndCallsSaveAll() {
      Playlist playlist = modifiablePlaylist("P");
      PlaylistItem item0 = mediaFileItem(playlist.getId(), 0);
      PlaylistItem item1 = mediaFileItem(playlist.getId(), 1);
      List<PlaylistItem> items = new ArrayList<>(List.of(item0, item1));
      when(itemRepository.findByPlaylistId(playlist.getId())).thenReturn(items);

      service.reorder(
          playlist.getId().getValue(), List.of(item1.getId().getValue(), item0.getId().getValue()));

      verify(itemRepository).saveAll(List.of(item1, item0));
    }

    @Test
    void reordersPlaylistReferenceItems() {
      Playlist playlist = modifiablePlaylist("P");
      Playlist inner = modifiablePlaylist("Inner");
      PlaylistItem file = mediaFileItem(playlist.getId(), 0);
      PlaylistItem ref = playlistRefItem(playlist.getId(), 1, inner.getId());

      when(itemRepository.findByPlaylistId(playlist.getId()))
          .thenReturn(new ArrayList<>(List.of(file, ref)));

      service.reorder(
          playlist.getId().getValue(), List.of(ref.getId().getValue(), file.getId().getValue()));

      assertThat(ref.getPosition().getValue()).isEqualTo(0);
      assertThat(file.getPosition().getValue()).isEqualTo(1);
    }

    @Test
    void singleItemReorderIsNoOp() {
      Playlist playlist = modifiablePlaylist("P");
      PlaylistItem item = mediaFileItem(playlist.getId(), 0);
      when(itemRepository.findByPlaylistId(playlist.getId()))
          .thenReturn(new ArrayList<>(List.of(item)));

      service.reorder(playlist.getId().getValue(), List.of(item.getId().getValue()));

      assertThat(item.getPosition().getValue()).isEqualTo(0);
      verify(itemRepository).saveAll(List.of(item));
    }

    @Test
    void rejectsUnknownItemId() {
      Playlist playlist = modifiablePlaylist("P");
      PlaylistItem item = mediaFileItem(playlist.getId(), 0);
      when(itemRepository.findByPlaylistId(playlist.getId())).thenReturn(List.of(item));

      assertThatThrownBy(
              () -> service.reorder(playlist.getId().getValue(), List.of(UUID.randomUUID())))
          .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsEmptyPlaylistWithNonEmptyOrderList() {
      Playlist playlist = modifiablePlaylist("P");
      when(itemRepository.findByPlaylistId(playlist.getId())).thenReturn(List.of());

      assertThatThrownBy(
              () -> service.reorder(playlist.getId().getValue(), List.of(UUID.randomUUID())))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  // ── Sorting ───────────────────────────────────────────────────────────────

  @Nested
  class Sorting {

    @Test
    void sortsByTitleAscending() {
      Playlist playlist =
          Playlist.createModifiable(PlaylistName.of("P"), SortField.TITLE, SortDirection.ASC);
      when(playlistRepository.findById(playlist.getId())).thenReturn(Optional.of(playlist));

      UUID id1 = UUID.randomUUID();
      UUID id2 = UUID.randomUUID();
      UUID id3 = UUID.randomUUID();

      PlaylistItem item1 = mediaFileItemWithMediaId(playlist.getId(), 0, id1);
      PlaylistItem item2 = mediaFileItemWithMediaId(playlist.getId(), 1, id2);
      PlaylistItem item3 = mediaFileItemWithMediaId(playlist.getId(), 2, id3);

      when(itemRepository.findByPlaylistId(playlist.getId()))
          .thenReturn(List.of(item1, item2, item3));
      when(mediaFileInfoPort.findByIds(any()))
          .thenReturn(
              Map.of(
                  id1, mediaInfo(id1, "Zebra"),
                  id2, mediaInfo(id2, "Apple"),
                  id3, mediaInfo(id3, "Mango")));

      List<PlaylistItem> sorted = service.getItems(playlist.getId().getValue());

      assertThat(sorted)
          .extracting(i -> i.getMediaFileId().toUUID())
          .containsExactly(id2, id3, id1);
    }

    @Test
    void sortsBySizeDescending() {
      Playlist playlist =
          Playlist.createModifiable(PlaylistName.of("P"), SortField.SIZE, SortDirection.DESC);
      when(playlistRepository.findById(playlist.getId())).thenReturn(Optional.of(playlist));

      UUID id1 = UUID.randomUUID();
      UUID id2 = UUID.randomUUID();

      PlaylistItem item1 = mediaFileItemWithMediaId(playlist.getId(), 0, id1);
      PlaylistItem item2 = mediaFileItemWithMediaId(playlist.getId(), 1, id2);

      when(itemRepository.findByPlaylistId(playlist.getId())).thenReturn(List.of(item1, item2));
      when(mediaFileInfoPort.findByIds(any()))
          .thenReturn(
              Map.of(
                  id1, mediaInfoWithSize(id1, 100L),
                  id2, mediaInfoWithSize(id2, 500L)));

      List<PlaylistItem> sorted = service.getItems(playlist.getId().getValue());

      assertThat(sorted)
          .extracting(i -> i.getMediaFileId().toUUID())
          .containsExactly(id2, id1); // 500 first (DESC)
    }

    @Test
    void defaultSortPreservesPosition() {
      Playlist playlist =
          Playlist.createModifiable(PlaylistName.of("P"), SortField.DEFAULT, SortDirection.ASC);
      when(playlistRepository.findById(playlist.getId())).thenReturn(Optional.of(playlist));

      UUID id1 = UUID.randomUUID();
      UUID id2 = UUID.randomUUID();

      PlaylistItem item1 = mediaFileItemWithMediaId(playlist.getId(), 0, id1);
      PlaylistItem item2 = mediaFileItemWithMediaId(playlist.getId(), 1, id2);

      List<PlaylistItem> ordered = List.of(item1, item2);
      when(itemRepository.findByPlaylistId(playlist.getId())).thenReturn(ordered);

      List<PlaylistItem> result = service.getItems(playlist.getId().getValue());

      assertThat(result).isEqualTo(ordered);
      verify(mediaFileInfoPort, never()).findByIds(any());
    }
  }

  // ── Helpers ───────────────────────────────────────────────────────────────

  private static Playlist modifiablePlaylist(final String name) {
    return Playlist.createModifiable(PlaylistName.of(name), SortField.DEFAULT, SortDirection.ASC);
  }

  private static Playlist directoryPlaylist(final String name) {
    return Playlist.createDirectoryBased(
        PlaylistName.of(name),
        eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySourceId.newId(),
        eu.noxone.phoniebox.playlist.domain.model.directorysource.SourcePath.of("/tmp"),
        SortField.DEFAULT,
        SortDirection.ASC);
  }

  private static PlaylistItem mediaFileItem(final PlaylistId playlistId, final int position) {
    return PlaylistItem.forMediaFile(
        playlistId, position, MediaFileReference.of(UUID.randomUUID()));
  }

  private static PlaylistItem playlistRefItem(
      final PlaylistId playlistId, final int position, final PlaylistId includedId) {
    return PlaylistItem.forPlaylist(playlistId, position, includedId);
  }

  private static PlaylistItem mediaFileItemWithMediaId(
      final PlaylistId playlistId, final int position, final UUID mediaId) {
    return PlaylistItem.forMediaFile(playlistId, position, MediaFileReference.of(mediaId));
  }

  private static MediaFileInfo mediaInfo(final UUID id, final String title) {
    return new MediaFileInfo(id, "file.mp3", title, null, null, 1000L, 180, Instant.now());
  }

  private static MediaFileInfo mediaInfoWithSize(final UUID id, final long size) {
    return new MediaFileInfo(id, "file.mp3", null, null, null, size, 180, Instant.now());
  }
}
