package eu.noxone.phoniebox.playlist.application.port.in;

import java.util.UUID;

/**
 * A single file entry in a fully-flattened playlist view. PLAYLIST reference items are expanded
 * recursively; only leaf files (MEDIA_FILE, DIRECTORY_FILE) appear here.
 *
 * @param itemType "MEDIA_FILE" or "DIRECTORY_FILE"
 * @param mediaFileId non-null for MEDIA_FILE items; null for DIRECTORY_FILE items
 * @param fileName display name — track title if set, otherwise the raw filename or path
 * @param trackTitle nullable; the ID3/tag title, if available
 * @param trackArtist nullable; the ID3/tag artist, if available
 * @param durationSeconds nullable; audio duration in seconds, if known
 * @param sourcePlaylistName null when the item is directly part of the requested playlist; the name
 *     of the inner playlist the item was pulled from otherwise
 * @param outerItemIndex the 0-based index of the top-level structural item (MEDIA_FILE or PLAYLIST
 *     reference) in the containing playlist that produced this entry; used by the UI to map
 *     resolved entries back to their editable structural counterparts
 */
public record ResolvedPlaylistItem(
    String itemType,
    UUID mediaFileId,
    String fileName,
    String trackTitle,
    String trackArtist,
    Integer durationSeconds,
    String sourcePlaylistName,
    int outerItemIndex) {}
