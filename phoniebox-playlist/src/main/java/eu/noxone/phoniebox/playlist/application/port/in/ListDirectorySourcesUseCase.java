package eu.noxone.phoniebox.playlist.application.port.in;

import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySource;
import java.util.List;

public interface ListDirectorySourcesUseCase {

  List<DirectorySource> listAll();
}
