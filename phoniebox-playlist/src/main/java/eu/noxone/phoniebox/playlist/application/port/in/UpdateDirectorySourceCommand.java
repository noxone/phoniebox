package eu.noxone.phoniebox.playlist.application.port.in;

import java.util.UUID;

public record UpdateDirectorySourceCommand(UUID id, String name, String path, String scanMode) {}
