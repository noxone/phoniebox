package eu.noxone.phoniebox.playlist.web.rest;

import jakarta.validation.constraints.NotBlank;

public record ConfigureDirectorySourceRequest(
    @NotBlank String name, @NotBlank String path, @NotBlank String scanMode) {}
