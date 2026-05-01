package eu.noxone.phoniebox.playlist.application.service;

import eu.noxone.phoniebox.playlist.application.port.in.ConfigureDirectorySourceCommand;
import eu.noxone.phoniebox.playlist.application.port.in.ConfigureDirectorySourceUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.DeleteDirectorySourceUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.GetDirectorySourceUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.ListDirectorySourcesUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.ScanDirectorySourceUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.UpdateDirectorySourceCommand;
import eu.noxone.phoniebox.playlist.application.port.in.UpdateDirectorySourceUseCase;
import eu.noxone.phoniebox.playlist.application.port.out.DirectoryScannerPort;
import eu.noxone.phoniebox.playlist.application.port.out.DirectorySourceRepository;
import eu.noxone.phoniebox.playlist.application.port.out.PlaylistRepository;
import eu.noxone.phoniebox.playlist.application.port.out.ScannedFile;
import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySource;
import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySourceId;
import eu.noxone.phoniebox.playlist.domain.model.directorysource.ScanMode;
import eu.noxone.phoniebox.playlist.domain.model.directorysource.SourceName;
import eu.noxone.phoniebox.playlist.domain.model.directorysource.SourcePath;
import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistName;
import eu.noxone.phoniebox.playlist.domain.model.playlist.SortDirection;
import eu.noxone.phoniebox.playlist.domain.model.playlist.SortField;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class DirectorySourceApplicationService
    implements ConfigureDirectorySourceUseCase,
        UpdateDirectorySourceUseCase,
        GetDirectorySourceUseCase,
        ListDirectorySourcesUseCase,
        DeleteDirectorySourceUseCase,
        ScanDirectorySourceUseCase {

  private final DirectorySourceRepository sourceRepository;
  private final PlaylistRepository playlistRepository;
  private final DirectoryScannerPort scanner;

  @Inject
  public DirectorySourceApplicationService(
      final DirectorySourceRepository sourceRepository,
      final PlaylistRepository playlistRepository,
      final DirectoryScannerPort scanner) {
    this.sourceRepository = sourceRepository;
    this.playlistRepository = playlistRepository;
    this.scanner = scanner;
  }

  @Override
  @Transactional
  public DirectorySource configure(final ConfigureDirectorySourceCommand command) {
    DirectorySource source =
        DirectorySource.create(
            SourceName.of(command.name()),
            SourcePath.of(command.path()),
            ScanMode.of(command.scanMode()));
    sourceRepository.save(source);
    return source;
  }

  @Override
  @Transactional
  public Optional<DirectorySource> update(final UpdateDirectorySourceCommand command) {
    return sourceRepository
        .findById(DirectorySourceId.of(command.id()))
        .map(
            source -> {
              source.update(
                  SourceName.of(command.name()),
                  SourcePath.of(command.path()),
                  ScanMode.of(command.scanMode()));
              return source;
            });
  }

  @Override
  public Optional<DirectorySource> findById(final UUID id) {
    return sourceRepository.findById(DirectorySourceId.of(id));
  }

  @Override
  public List<DirectorySource> listAll() {
    return sourceRepository.findAll();
  }

  @Override
  @Transactional
  public boolean delete(final UUID id) {
    DirectorySourceId sourceId = DirectorySourceId.of(id);
    playlistRepository.deleteBySourceId(sourceId);
    return sourceRepository.deleteById(sourceId);
  }

  @Override
  @Transactional
  public List<Playlist> scan(final UUID sourceId) {
    DirectorySource source =
        sourceRepository
            .findById(DirectorySourceId.of(sourceId))
            .orElseThrow(
                () -> new IllegalArgumentException("Directory source not found: " + sourceId));

    // Remove existing playlists for this source before re-creating them
    playlistRepository.deleteBySourceId(source.getId());

    Path rootPath = Path.of(source.getPath().getValue());
    List<Playlist> created = new ArrayList<>();

    if (ScanMode.SINGLE_PLAYLIST.equals(source.getScanMode())) {
      List<ScannedFile> files = scanner.scan(rootPath, true);
      if (!files.isEmpty()) {
        Playlist playlist =
            Playlist.createDirectoryBased(
                PlaylistName.of(rootPath.getFileName().toString()),
                source.getId(),
                SourcePath.of(rootPath.toString()),
                SortField.DEFAULT,
                SortDirection.ASC);
        playlistRepository.save(playlist);
        created.add(playlist);
      }
    } else {
      // MULTI_PLAYLIST: one playlist per immediate subdirectory
      for (Path subdir : scanner.listSubdirectories(rootPath)) {
        List<ScannedFile> files = scanner.scan(subdir, false);
        if (!files.isEmpty()) {
          Playlist playlist =
              Playlist.createDirectoryBased(
                  PlaylistName.of(subdir.getFileName().toString()),
                  source.getId(),
                  SourcePath.of(subdir.toString()),
                  SortField.DEFAULT,
                  SortDirection.ASC);
          playlistRepository.save(playlist);
          created.add(playlist);
        }
      }
    }

    return created;
  }
}
