package eu.noxone.phoniebox.playlist.application.port.out;

import java.nio.file.Path;

/** A media file discovered during a directory scan. */
public record ScannedFile(Path path, String fileName, long sizeInBytes) {}
