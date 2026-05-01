package eu.noxone.phoniebox.playlist.domain.model.playlist;

import eu.noxone.phoniebox.shared.domain.DefaultDomainAttribute;
import java.util.Set;

public final class PlaylistType extends DefaultDomainAttribute<String> {

  private static final Set<String> VALID = Set.of("MODIFIABLE", "DIRECTORY_BASED");

  public static final PlaylistType MODIFIABLE = new PlaylistType("MODIFIABLE");
  public static final PlaylistType DIRECTORY_BASED = new PlaylistType("DIRECTORY_BASED");

  private PlaylistType(final String value) {
    super(value);
  }

  public static PlaylistType of(final String value) {
    if (!VALID.contains(value)) {
      throw new IllegalArgumentException("Invalid PlaylistType: " + value);
    }
    return new PlaylistType(value);
  }
}
