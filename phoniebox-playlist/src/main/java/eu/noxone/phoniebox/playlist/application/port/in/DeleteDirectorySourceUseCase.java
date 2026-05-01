package eu.noxone.phoniebox.playlist.application.port.in;

import java.util.UUID;

public interface DeleteDirectorySourceUseCase {

  boolean delete(UUID id);
}
