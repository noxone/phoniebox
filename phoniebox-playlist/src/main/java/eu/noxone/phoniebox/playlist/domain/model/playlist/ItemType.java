package eu.noxone.phoniebox.playlist.domain.model.playlist;

import eu.noxone.phoniebox.shared.domain.DefaultDomainAttribute;
import java.util.Set;

public final class ItemType extends DefaultDomainAttribute<String> {

  private static final Set<String> VALID = Set.of("MEDIA_FILE", "PLAYLIST");

  public static final ItemType MEDIA_FILE = new ItemType("MEDIA_FILE");
  public static final ItemType PLAYLIST = new ItemType("PLAYLIST");

  private ItemType(final String value) {
    super(value);
  }

  public static ItemType of(final String value) {
    if (!VALID.contains(value)) {
      throw new IllegalArgumentException("Invalid ItemType: " + value);
    }
    return new ItemType(value);
  }
}
