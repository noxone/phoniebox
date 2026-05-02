package eu.noxone.phoniebox.app.playback;

import eu.noxone.phoniebox.audio.application.PlaybackState;
import eu.noxone.phoniebox.audio.application.port.in.PlaybackControlUseCase;
import eu.noxone.phoniebox.audio.application.port.out.TrackCompletionPort;
import eu.noxone.phoniebox.playlist.application.port.in.GetPlaylistItemsUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.GetPlaylistUseCase;
import eu.noxone.phoniebox.playlist.domain.model.playlist.ItemType;
import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItem;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Bridges playlist and audio modules to provide server-side playlist playback with auto-advance.
 * Lives in phoniebox-app because it depends on both phoniebox-playlist and phoniebox-audio.
 */
@ApplicationScoped
public class PlaylistPlaybackOrchestrator implements TrackCompletionPort {

  private record PlayableTrack(String kind, UUID id) {}

  public record PlaylistContext(
      UUID playlistId,
      String playlistName,
      int position,
      int size,
      boolean hasPrevious,
      boolean hasNext) {}

  private final PlaybackControlUseCase playbackControl;
  private final GetPlaylistUseCase getPlaylist;
  private final GetPlaylistItemsUseCase getPlaylistItems;

  // All state guarded by 'this'
  private List<PlayableTrack> tracks = List.of();
  private int position = 0;
  private UUID activePlaylistId = null;
  private String activePlaylistName = null;

  @Inject
  public PlaylistPlaybackOrchestrator(
      final PlaybackControlUseCase playbackControl,
      final GetPlaylistUseCase getPlaylist,
      final GetPlaylistItemsUseCase getPlaylistItems) {
    this.playbackControl = playbackControl;
    this.getPlaylist = getPlaylist;
    this.getPlaylistItems = getPlaylistItems;
  }

  /** Called by the audio service when a track ends naturally (not stopped by the user). */
  @Override
  public void onTrackCompleted(final String kind, final UUID trackId) {
    final PlayableTrack next;
    synchronized (this) {
      if (activePlaylistId == null) return;
      int nextPos = position + 1;
      if (nextPos >= tracks.size()) {
        clearState();
        return;
      }
      position = nextPos;
      next = tracks.get(nextPos);
    }
    // Call outside the synchronized block to avoid holding our lock while acquiring audio lock
    playbackControl.play(next.kind(), next.id());
  }

  public PlaybackState startPlaylist(final UUID playlistId) {
    Playlist playlist =
        getPlaylist
            .findById(playlistId)
            .orElseThrow(() -> new IllegalArgumentException("Playlist not found: " + playlistId));

    List<PlayableTrack> resolved = resolveItems(playlistId, 0);
    if (resolved.isEmpty()) {
      throw new IllegalStateException(
          "Playlist contains no directly playable items (only media files are supported)");
    }

    final PlayableTrack first;
    synchronized (this) {
      activePlaylistId = playlistId;
      activePlaylistName = playlist.getName().getValue();
      tracks = resolved;
      position = 0;
      first = resolved.get(0);
    }
    return playbackControl.play(first.kind(), first.id());
  }

  public PlaybackState next() {
    final PlayableTrack track;
    synchronized (this) {
      if (activePlaylistId == null) throw new IllegalStateException("No playlist is active");
      if (position + 1 >= tracks.size()) throw new IllegalStateException("Already at last track");
      position++;
      track = tracks.get(position);
    }
    return playbackControl.play(track.kind(), track.id());
  }

  public PlaybackState previous() {
    final PlayableTrack track;
    synchronized (this) {
      if (activePlaylistId == null) throw new IllegalStateException("No playlist is active");
      if (position <= 0) throw new IllegalStateException("Already at first track");
      position--;
      track = tracks.get(position);
    }
    return playbackControl.play(track.kind(), track.id());
  }

  public synchronized PlaylistContext getContext() {
    if (activePlaylistId == null) return null;
    return new PlaylistContext(
        activePlaylistId,
        activePlaylistName,
        position,
        tracks.size(),
        position > 0,
        position < tracks.size() - 1);
  }

  public synchronized void clear() {
    clearState();
  }

  private void clearState() {
    activePlaylistId = null;
    activePlaylistName = null;
    tracks = List.of();
    position = 0;
  }

  private List<PlayableTrack> resolveItems(final UUID playlistId, final int depth) {
    if (depth > 4) return List.of();
    List<PlaylistItem> items;
    try {
      items = getPlaylistItems.getItems(playlistId);
    } catch (Exception e) {
      return List.of();
    }
    List<PlayableTrack> result = new ArrayList<>();
    for (PlaylistItem item : items) {
      if (ItemType.MEDIA_FILE.equals(item.getItemType()) && item.getMediaFileId() != null) {
        result.add(new PlayableTrack("MEDIA_FILE", item.getMediaFileId().toUUID()));
      } else if (ItemType.PLAYLIST.equals(item.getItemType())
          && item.getIncludedPlaylistId() != null) {
        result.addAll(resolveItems(item.getIncludedPlaylistId().getValue(), depth + 1));
      }
      // DIRECTORY_FILE: no UUID, not playable via current audio API
    }
    return result;
  }
}
