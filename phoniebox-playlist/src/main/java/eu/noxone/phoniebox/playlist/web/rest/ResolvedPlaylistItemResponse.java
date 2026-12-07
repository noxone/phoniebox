package eu.noxone.phoniebox.playlist.web.rest;

import eu.noxone.phoniebox.playlist.application.port.in.ResolvedPlaylistItem;
import java.util.UUID;

public record ResolvedPlaylistItemResponse(
    String itemType,
    UUID mediaFileId,
    String fileName,
    String trackTitle,
    String trackArtist,
    Integer durationSeconds,
    String sourcePlaylistName,
    int outerItemIndex) {

  public static ResolvedPlaylistItemResponse from(final ResolvedPlaylistItem item) {
    return new ResolvedPlaylistItemResponse(
        item.itemType(),
        item.mediaFileId(),
        item.fileName(),
        item.trackTitle(),
        item.trackArtist(),
        item.durationSeconds(),
        item.sourcePlaylistName(),
        item.outerItemIndex());
  }
}
