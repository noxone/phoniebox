package eu.noxone.phoniebox.playlist.domain.model.playlist;

import eu.noxone.phoniebox.shared.domain.DefaultDomainAttribute;
import java.util.Set;

/**
 * The field by which playlist items are sorted.
 *
 * <ul>
 *   <li>{@code DEFAULT} — natural order: user-defined position for modifiable playlists, filename
 *       for directory-based playlists.
 *   <li>Other values — sort by the corresponding audio metadata field.
 * </ul>
 */
public final class SortField extends DefaultDomainAttribute<String> {

  private static final Set<String> VALID =
      Set.of("DEFAULT", "DATE", "TITLE", "ARTIST", "ALBUM", "SIZE", "LENGTH");

  public static final SortField DEFAULT = new SortField("DEFAULT");
  public static final SortField DATE = new SortField("DATE");
  public static final SortField TITLE = new SortField("TITLE");
  public static final SortField ARTIST = new SortField("ARTIST");
  public static final SortField ALBUM = new SortField("ALBUM");
  public static final SortField SIZE = new SortField("SIZE");
  public static final SortField LENGTH = new SortField("LENGTH");

  private SortField(final String value) {
    super(value);
  }

  public static SortField of(final String value) {
    if (!VALID.contains(value)) {
      throw new IllegalArgumentException("Invalid SortField: " + value);
    }
    return new SortField(value);
  }
}
