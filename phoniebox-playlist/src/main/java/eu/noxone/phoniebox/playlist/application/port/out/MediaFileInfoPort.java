package eu.noxone.phoniebox.playlist.application.port.out;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Outbound port for reading media file metadata from the media module. */
public interface MediaFileInfoPort {

  Optional<MediaFileInfo> findById(UUID id);

  Map<UUID, MediaFileInfo> findByIds(Set<UUID> ids);
}
