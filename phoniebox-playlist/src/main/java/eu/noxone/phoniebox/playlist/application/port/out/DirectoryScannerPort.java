package eu.noxone.phoniebox.playlist.application.port.out;

import java.nio.file.Path;
import java.util.List;

/** Outbound port for scanning a filesystem directory for supported media files. */
public interface DirectoryScannerPort {

  /**
   * Lists supported media files in {@code directory}.
   *
   * @param directory the directory to scan
   * @param recursive {@code true} to walk all subdirectories; {@code false} for direct children
   *     only
   */
  List<ScannedFile> scan(Path directory, boolean recursive);

  /** Returns the immediate subdirectories of {@code directory}. */
  List<Path> listSubdirectories(Path directory);
}
