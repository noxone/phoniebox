package eu.noxone.phoniebox.playlist.domain.model.playlist;

import eu.noxone.phoniebox.shared.domain.valueobject.AbstractId;
import java.util.UUID;

public final class PlaylistItemId extends AbstractId {

  private PlaylistItemId(final UUID value) {
    super(value);
  }

  public static PlaylistItemId newId() {
    return new PlaylistItemId(UUID.randomUUID());
  }

  public static PlaylistItemId of(final UUID value) {
    return new PlaylistItemId(value);
  }

  public static PlaylistItemId of(final String value) {
    return new PlaylistItemId(UUID.fromString(value));
  }
}
