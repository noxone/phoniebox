package eu.noxone.phoniebox.playlist.web.rest;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record AddPlaylistItemRequest(
    @NotBlank String itemType, UUID mediaFileId, UUID includedPlaylistId) {}
