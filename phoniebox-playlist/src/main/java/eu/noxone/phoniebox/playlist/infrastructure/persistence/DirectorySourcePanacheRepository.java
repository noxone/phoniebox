package eu.noxone.phoniebox.playlist.infrastructure.persistence;

import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySource;
import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySourceId;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class DirectorySourcePanacheRepository
    implements PanacheRepositoryBase<DirectorySource, DirectorySourceId> {}
