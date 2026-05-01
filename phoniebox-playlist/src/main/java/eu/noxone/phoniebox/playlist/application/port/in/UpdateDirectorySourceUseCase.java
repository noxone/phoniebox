package eu.noxone.phoniebox.playlist.application.port.in;

import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySource;
import java.util.Optional;

public interface UpdateDirectorySourceUseCase {

  Optional<DirectorySource> update(UpdateDirectorySourceCommand command);
}
