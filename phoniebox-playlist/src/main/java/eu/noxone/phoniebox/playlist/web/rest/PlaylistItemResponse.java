package eu.noxone.phoniebox.playlist.web.rest;

import eu.noxone.phoniebox.playlist.application.port.out.MediaFileInfo;
import eu.noxone.phoniebox.playlist.application.port.out.ScannedFile;
import eu.noxone.phoniebox.playlist.domain.model.playlist.ItemType;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItem;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record PlaylistItemResponse(
    UUID itemId,
    Integer position,
    String itemType,
    UUID mediaFileId,
    String fileName,
    String trackTitle,
    String trackArtist,
    String trackAlbum,
    Long sizeInBytes,
    Integer durationSeconds,
    Instant uploadedAt,
    UUID includedPlaylistId,
    String includedPlaylistName,
    String filePath) {

  public static PlaylistItemResponse fromMediaFileItem(
      final PlaylistItem item, final Map<UUID, MediaFileInfo> infoMap) {
    UUID mediaFileUuid = item.getMediaFileId().toUUID();
    MediaFileInfo info = infoMap.get(mediaFileUuid);
    return new PlaylistItemResponse(
        item.getId().getValue(),
        item.getPosition().getValue(),
        ItemType.MEDIA_FILE.getValue(),
        mediaFileUuid,
        info != null ? info.fileName() : null,
        info != null ? info.trackTitle() : null,
        info != null ? info.trackArtist() : null,
        info != null ? info.trackAlbum() : null,
        info != null ? info.sizeInBytes() : null,
        info != null ? info.durationSeconds() : null,
        info != null ? info.uploadedAt() : null,
        null,
        null,
        null);
  }

  public static PlaylistItemResponse fromPlaylistRefItem(
      final PlaylistItem item, final String playlistName) {
    return new PlaylistItemResponse(
        item.getId().getValue(),
        item.getPosition().getValue(),
        ItemType.PLAYLIST.getValue(),
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        item.getIncludedPlaylistId().getValue(),
        playlistName,
        null);
  }

  public static PlaylistItemResponse fromDirectoryFile(final ScannedFile file) {
    return new PlaylistItemResponse(
        null,
        null,
        "DIRECTORY_FILE",
        null,
        file.fileName(),
        null,
        null,
        null,
        file.sizeInBytes(),
        null,
        null,
        null,
        null,
        file.path().toString());
  }
}
