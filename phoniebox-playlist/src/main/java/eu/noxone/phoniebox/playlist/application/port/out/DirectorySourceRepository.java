package eu.noxone.phoniebox.playlist.application.port.out;

import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySource;
import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySourceId;
import java.util.List;
import java.util.Optional;

public interface DirectorySourceRepository {

  void save(DirectorySource source);

  Optional<DirectorySource> findById(DirectorySourceId id);

  List<DirectorySource> findAll();

  boolean deleteById(DirectorySourceId id);
}
