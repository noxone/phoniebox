package eu.noxone.phoniebox.playlist.domain.model.playlist;

import eu.noxone.phoniebox.shared.domain.DefaultDomainAttribute;

public final class ItemPosition extends DefaultDomainAttribute<Integer> {

  private ItemPosition(final Integer value) {
    super(value);
  }

  public static ItemPosition of(final int value) {
    return new ItemPosition(value);
  }
}
