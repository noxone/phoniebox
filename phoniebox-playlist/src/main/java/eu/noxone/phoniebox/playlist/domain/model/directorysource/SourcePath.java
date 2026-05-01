package eu.noxone.phoniebox.playlist.domain.model.directorysource;

import eu.noxone.phoniebox.shared.domain.DefaultDomainAttribute;

public final class SourcePath extends DefaultDomainAttribute<String> {

  private SourcePath(final String value) {
    super(value);
  }

  public static SourcePath of(final String value) {
    return new SourcePath(value);
  }
}
