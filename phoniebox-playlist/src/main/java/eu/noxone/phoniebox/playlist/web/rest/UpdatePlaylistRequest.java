package eu.noxone.phoniebox.playlist.web.rest;

import jakarta.validation.constraints.NotBlank;

public record UpdatePlaylistRequest(
    @NotBlank String name, String sortField, String sortDirection) {}
