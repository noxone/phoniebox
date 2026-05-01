package eu.noxone.phoniebox.playlist.application.port.out;

import java.time.Instant;
import java.util.UUID;

/** Read-only view of a media file, as seen by the playlist module. */
public record MediaFileInfo(
    UUID id,
    String fileName,
    String trackTitle,
    String trackArtist,
    String trackAlbum,
    Long sizeInBytes,
    Integer durationSeconds,
    Instant uploadedAt) {}
