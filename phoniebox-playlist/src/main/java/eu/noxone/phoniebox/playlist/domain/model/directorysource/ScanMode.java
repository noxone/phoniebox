package eu.noxone.phoniebox.playlist.domain.model.directorysource;

import eu.noxone.phoniebox.shared.domain.DefaultDomainAttribute;
import java.util.Set;

/**
 * Controls how a {@link DirectorySource} is converted into playlists when scanned.
 *
 * <ul>
 *   <li>{@code SINGLE_PLAYLIST} — all files found recursively under the configured path form one
 *       playlist.
 *   <li>{@code MULTI_PLAYLIST} — each immediate subdirectory becomes its own playlist containing
 *       only the files directly in that subdirectory (no further recursion).
 * </ul>
 */
public final class ScanMode extends DefaultDomainAttribute<String> {

  private static final Set<String> VALID = Set.of("SINGLE_PLAYLIST", "MULTI_PLAYLIST");

  public static final ScanMode SINGLE_PLAYLIST = new ScanMode("SINGLE_PLAYLIST");
  public static final ScanMode MULTI_PLAYLIST = new ScanMode("MULTI_PLAYLIST");

  private ScanMode(final String value) {
    super(value);
  }

  public static ScanMode of(final String value) {
    if (!VALID.contains(value)) {
      throw new IllegalArgumentException("Invalid ScanMode: " + value);
    }
    return new ScanMode(value);
  }
}
