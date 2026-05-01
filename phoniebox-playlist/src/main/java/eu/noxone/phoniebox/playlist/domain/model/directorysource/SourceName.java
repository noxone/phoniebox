package eu.noxone.phoniebox.playlist.domain.model.directorysource;

import eu.noxone.phoniebox.shared.domain.DefaultDomainAttribute;

public final class SourceName extends DefaultDomainAttribute<String> {

  private SourceName(final String value) {
    super(value);
  }

  public static SourceName of(final String value) {
    return new SourceName(value);
  }
}
