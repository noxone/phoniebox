package eu.noxone.phoniebox.playlist.application.port.in;

public record ConfigureDirectorySourceCommand(String name, String path, String scanMode) {}
