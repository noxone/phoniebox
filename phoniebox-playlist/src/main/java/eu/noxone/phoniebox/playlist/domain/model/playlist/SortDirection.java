package eu.noxone.phoniebox.playlist.domain.model.playlist;

import eu.noxone.phoniebox.shared.domain.DefaultDomainAttribute;
import java.util.Set;

public final class SortDirection extends DefaultDomainAttribute<String> {

  private static final Set<String> VALID = Set.of("ASC", "DESC");

  public static final SortDirection ASC = new SortDirection("ASC");
  public static final SortDirection DESC = new SortDirection("DESC");

  private SortDirection(final String value) {
    super(value);
  }

  public static SortDirection of(final String value) {
    if (!VALID.contains(value)) {
      throw new IllegalArgumentException("Invalid SortDirection: " + value);
    }
    return new SortDirection(value);
  }
}
