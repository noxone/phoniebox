package eu.noxone.phoniebox.playlist.web.rest;

import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
import java.util.UUID;

public record PlaylistResponse(
    UUID id,
    String name,
    String type,
    String sortField,
    String sortDirection,
    UUID sourceId,
    String sourcePath) {

  public static PlaylistResponse from(final Playlist playlist) {
    return new PlaylistResponse(
        playlist.getId().getValue(),
        playlist.getName().getValue(),
        playlist.getType().getValue(),
        playlist.getSortField().getValue(),
        playlist.getSortDirection().getValue(),
        playlist.getSourceId() != null ? playlist.getSourceId().getValue() : null,
        playlist.getSourcePath() != null ? playlist.getSourcePath().getValue() : null);
  }
}
