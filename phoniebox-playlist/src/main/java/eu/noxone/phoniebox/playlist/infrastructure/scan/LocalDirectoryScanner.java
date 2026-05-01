package eu.noxone.phoniebox.playlist.infrastructure.scan;

import eu.noxone.phoniebox.playlist.application.port.out.DirectoryScannerPort;
import eu.noxone.phoniebox.playlist.application.port.out.ScannedFile;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

@ApplicationScoped
public class LocalDirectoryScanner implements DirectoryScannerPort {

  private static final Set<String> SUPPORTED_EXTENSIONS =
      Set.of("mp3", "wav", "flac", "ogg", "m4a", "aac", "wma", "opus");

  @Override
  public List<ScannedFile> scan(final Path directory, final boolean recursive) {
    if (!Files.isDirectory(directory)) {
      return List.of();
    }
    try (Stream<Path> stream = recursive ? Files.walk(directory) : Files.list(directory)) {
      return stream
          .filter(Files::isRegularFile)
          .filter(LocalDirectoryScanner::isSupportedMedia)
          .sorted()
          .map(LocalDirectoryScanner::toScannedFile)
          .toList();
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to scan directory: " + directory, e);
    }
  }

  @Override
  public List<Path> listSubdirectories(final Path directory) {
    if (!Files.isDirectory(directory)) {
      return List.of();
    }
    try (Stream<Path> stream = Files.list(directory)) {
      return stream.filter(Files::isDirectory).sorted().toList();
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to list subdirectories: " + directory, e);
    }
  }

  private static boolean isSupportedMedia(final Path path) {
    String name = path.getFileName().toString();
    int dot = name.lastIndexOf('.');
    if (dot < 0) return false;
    return SUPPORTED_EXTENSIONS.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT));
  }

  private static ScannedFile toScannedFile(final Path path) {
    try {
      return new ScannedFile(path, path.getFileName().toString(), Files.size(path));
    } catch (IOException e) {
      return new ScannedFile(path, path.getFileName().toString(), 0L);
    }
  }
}
