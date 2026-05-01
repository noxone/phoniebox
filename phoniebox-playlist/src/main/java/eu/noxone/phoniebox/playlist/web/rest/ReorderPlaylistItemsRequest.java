package eu.noxone.phoniebox.playlist.web.rest;

import java.util.List;
import java.util.UUID;

public record ReorderPlaylistItemsRequest(List<UUID> orderedItemIds) {}
