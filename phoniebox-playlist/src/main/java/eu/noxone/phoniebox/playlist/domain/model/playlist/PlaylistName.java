package eu.noxone.phoniebox.playlist.domain.model.playlist;

import eu.noxone.phoniebox.shared.domain.DefaultDomainAttribute;

public final class PlaylistName extends DefaultDomainAttribute<String> {

  private PlaylistName(final String value) {
    super(value);
  }

  public static PlaylistName of(final String value) {
    return new PlaylistName(value);
  }
}
