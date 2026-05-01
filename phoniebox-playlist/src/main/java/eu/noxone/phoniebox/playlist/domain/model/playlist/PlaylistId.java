package eu.noxone.phoniebox.playlist.domain.model.playlist;

import eu.noxone.phoniebox.shared.domain.valueobject.AbstractId;
import java.util.UUID;

public final class PlaylistId extends AbstractId {

  private PlaylistId(final UUID value) {
    super(value);
  }

  public static PlaylistId newId() {
    return new PlaylistId(UUID.randomUUID());
  }

  public static PlaylistId of(final UUID value) {
    return new PlaylistId(value);
  }

  public static PlaylistId of(final String value) {
    return new PlaylistId(UUID.fromString(value));
  }
}
