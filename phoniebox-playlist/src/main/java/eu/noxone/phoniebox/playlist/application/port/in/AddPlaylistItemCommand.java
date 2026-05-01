package eu.noxone.phoniebox.playlist.application.port.in;

import java.util.UUID;

/**
 * @param playlistId the modifiable playlist to add the item to
 * @param itemType either {@code "MEDIA_FILE"} or {@code "PLAYLIST"}
 * @param mediaFileId set when itemType is {@code "MEDIA_FILE"}
 * @param includedPlaylistId set when itemType is {@code "PLAYLIST"}
 */
public record AddPlaylistItemCommand(
    UUID playlistId, String itemType, UUID mediaFileId, UUID includedPlaylistId) {}
