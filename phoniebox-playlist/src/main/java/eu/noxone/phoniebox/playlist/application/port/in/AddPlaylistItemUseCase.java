package eu.noxone.phoniebox.playlist.application.port.in;

import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItem;

public interface AddPlaylistItemUseCase {

  PlaylistItem addItem(AddPlaylistItemCommand command);
}
