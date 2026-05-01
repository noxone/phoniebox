package eu.noxone.phoniebox.playlist.domain.model.directorysource;

import eu.noxone.phoniebox.shared.domain.valueobject.AbstractId;
import java.util.UUID;

public final class DirectorySourceId extends AbstractId {

  private DirectorySourceId(final UUID value) {
    super(value);
  }

  public static DirectorySourceId newId() {
    return new DirectorySourceId(UUID.randomUUID());
  }

  public static DirectorySourceId of(final UUID value) {
    return new DirectorySourceId(value);
  }

  public static DirectorySourceId of(final String value) {
    return new DirectorySourceId(UUID.fromString(value));
  }
}
