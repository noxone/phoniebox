package eu.noxone.phoniebox.playlist.application.port.in;

import java.util.UUID;

public record UpdatePlaylistCommand(UUID id, String name, String sortField, String sortDirection) {}
