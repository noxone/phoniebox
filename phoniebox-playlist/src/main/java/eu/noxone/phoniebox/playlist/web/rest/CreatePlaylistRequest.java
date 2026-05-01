package eu.noxone.phoniebox.playlist.web.rest;

import jakarta.validation.constraints.NotBlank;

public record CreatePlaylistRequest(
    @NotBlank String name, String sortField, String sortDirection) {}
