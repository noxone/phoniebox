package eu.noxone.phoniebox.playlist.domain.model.playlist;

import eu.noxone.phoniebox.shared.domain.DefaultDomainAttribute;
import java.util.UUID;

/**
 * A reference to an external media file, stored as a UUID string. Keeps the playlist domain
 * independent from the media module while still providing a typed, validated handle to a file.
 */
public final class MediaFileReference extends DefaultDomainAttribute<String> {

  private MediaFileReference(final String value) {
    super(value);
  }

  public static MediaFileReference of(final UUID id) {
    return new MediaFileReference(id.toString());
  }

  public static MediaFileReference of(final String id) {
    UUID.fromString(id); // validate format
    return new MediaFileReference(id);
  }

  public UUID toUUID() {
    return UUID.fromString(getValue());
  }
}
