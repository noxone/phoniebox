package eu.noxone.phoniebox.playlist.web.rest;

import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySource;
import java.util.UUID;

public record DirectorySourceResponse(UUID id, String name, String path, String scanMode) {

  public static DirectorySourceResponse from(final DirectorySource source) {
    return new DirectorySourceResponse(
        source.getId().getValue(),
        source.getName().getValue(),
        source.getPath().getValue(),
        source.getScanMode().getValue());
  }
}
