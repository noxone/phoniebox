package eu.noxone.phoniebox.playlist.application.port.in;

import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySource;
import java.util.Optional;
import java.util.UUID;

public interface GetDirectorySourceUseCase {

  Optional<DirectorySource> findById(UUID id);
}
