package eu.noxone.phoniebox.playlist.application.port.in;

public record CreatePlaylistCommand(String name, String sortField, String sortDirection) {}
