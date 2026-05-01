package eu.noxone.phoniebox.playlist.application.port.in;

import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySource;

public interface ConfigureDirectorySourceUseCase {

  DirectorySource configure(ConfigureDirectorySourceCommand command);
}
