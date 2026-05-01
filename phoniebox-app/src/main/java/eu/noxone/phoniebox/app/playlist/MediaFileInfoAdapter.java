package eu.noxone.phoniebox.app.playlist;

import eu.noxone.phoniebox.media.application.port.out.MediaFileRepository;
import eu.noxone.phoniebox.media.domain.model.audio.AudioMetadata;
import eu.noxone.phoniebox.media.domain.model.mediafile.MediaFile;
import eu.noxone.phoniebox.media.domain.model.mediafile.MediaFileId;
import eu.noxone.phoniebox.playlist.application.port.out.MediaFileInfo;
import eu.noxone.phoniebox.playlist.application.port.out.MediaFileInfoPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Bridges the playlist module's {@link MediaFileInfoPort} to the media module's {@link
 * MediaFileRepository}, enabling the playlist service to read media file metadata without a direct
 * module dependency.
 */
@ApplicationScoped
public class MediaFileInfoAdapter implements MediaFileInfoPort {

  private final MediaFileRepository mediaFileRepository;

  @Inject
  public MediaFileInfoAdapter(final MediaFileRepository mediaFileRepository) {
    this.mediaFileRepository = mediaFileRepository;
  }

  @Override
  public Optional<MediaFileInfo> findById(final UUID id) {
    return mediaFileRepository.findById(MediaFileId.of(id)).map(MediaFileInfoAdapter::toInfo);
  }

  @Override
  public Map<UUID, MediaFileInfo> findByIds(final Set<UUID> ids) {
    Map<UUID, MediaFileInfo> result = new HashMap<>();
    for (UUID id : ids) {
      mediaFileRepository.findById(MediaFileId.of(id)).ifPresent(f -> result.put(id, toInfo(f)));
    }
    return result;
  }

  private static MediaFileInfo toInfo(final MediaFile file) {
    AudioMetadata audio = file.getAudioMetadata().orElse(null);
    return new MediaFileInfo(
        file.getId().getValue(),
        file.getMetadata().getOriginalFileName().getValue(),
        audio != null && audio.getTitle() != null ? audio.getTitle().getValue() : null,
        audio != null && audio.getArtist() != null ? audio.getArtist().getValue() : null,
        audio != null && audio.getAlbum() != null ? audio.getAlbum().getValue() : null,
        file.getMetadata().getSizeInBytes().getValue(),
        audio != null && audio.getDuration() != null ? audio.getDuration().getValue() : null,
        file.getUploadedAt().getValue());
  }
}
