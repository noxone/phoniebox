package eu.noxone.phoniebox.playlist.web.rest;

import eu.noxone.phoniebox.playlist.application.port.in.AddPlaylistItemCommand;
import eu.noxone.phoniebox.playlist.application.port.in.AddPlaylistItemUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.CreatePlaylistCommand;
import eu.noxone.phoniebox.playlist.application.port.in.CreatePlaylistUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.DeletePlaylistUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.GetDirectoryPlaylistItemsUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.GetPlaylistItemsUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.GetPlaylistUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.ListPlaylistsUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.RemovePlaylistItemUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.ReorderPlaylistItemsUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.ResolvePlaylistItemsUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.ResolvedPlaylistItem;
import eu.noxone.phoniebox.playlist.application.port.in.UpdatePlaylistCommand;
import eu.noxone.phoniebox.playlist.application.port.in.UpdatePlaylistUseCase;
import eu.noxone.phoniebox.playlist.application.port.out.MediaFileInfo;
import eu.noxone.phoniebox.playlist.application.port.out.ScannedFile;
import eu.noxone.phoniebox.playlist.domain.model.playlist.ItemType;
import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItem;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistType;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Path("/api/playlists")
@Produces(MediaType.APPLICATION_JSON)
public class PlaylistResource {

  private final CreatePlaylistUseCase createUseCase;
  private final UpdatePlaylistUseCase updateUseCase;
  private final GetPlaylistUseCase getUseCase;
  private final ListPlaylistsUseCase listUseCase;
  private final DeletePlaylistUseCase deleteUseCase;
  private final AddPlaylistItemUseCase addItemUseCase;
  private final RemovePlaylistItemUseCase removeItemUseCase;
  private final ReorderPlaylistItemsUseCase reorderUseCase;
  private final GetPlaylistItemsUseCase getItemsUseCase;
  private final GetDirectoryPlaylistItemsUseCase getDirItemsUseCase;
  private final ListPlaylistsUseCase listPlaylistsUseCase;
  private final ResolvePlaylistItemsUseCase resolveUseCase;

  @Inject
  public PlaylistResource(
      final CreatePlaylistUseCase createUseCase,
      final UpdatePlaylistUseCase updateUseCase,
      final GetPlaylistUseCase getUseCase,
      final ListPlaylistsUseCase listUseCase,
      final DeletePlaylistUseCase deleteUseCase,
      final AddPlaylistItemUseCase addItemUseCase,
      final RemovePlaylistItemUseCase removeItemUseCase,
      final ReorderPlaylistItemsUseCase reorderUseCase,
      final GetPlaylistItemsUseCase getItemsUseCase,
      final GetDirectoryPlaylistItemsUseCase getDirItemsUseCase,
      final ResolvePlaylistItemsUseCase resolveUseCase) {
    this.createUseCase = createUseCase;
    this.updateUseCase = updateUseCase;
    this.getUseCase = getUseCase;
    this.listUseCase = listUseCase;
    this.deleteUseCase = deleteUseCase;
    this.addItemUseCase = addItemUseCase;
    this.removeItemUseCase = removeItemUseCase;
    this.reorderUseCase = reorderUseCase;
    this.getItemsUseCase = getItemsUseCase;
    this.getDirItemsUseCase = getDirItemsUseCase;
    this.listPlaylistsUseCase = listUseCase;
    this.resolveUseCase = resolveUseCase;
  }

  @GET
  public List<PlaylistResponse> listAll() {
    return listUseCase.listAll().stream().map(PlaylistResponse::from).toList();
  }

  @GET
  @Path("/{id}")
  public Response findById(@PathParam("id") final UUID id) {
    return getUseCase
        .findById(id)
        .map(PlaylistResponse::from)
        .map(Response::ok)
        .orElse(Response.status(Response.Status.NOT_FOUND))
        .build();
  }

  @POST
  @Consumes(MediaType.APPLICATION_JSON)
  public Response create(@Valid final CreatePlaylistRequest request) {
    String sortField = request.sortField() != null ? request.sortField() : "DEFAULT";
    String sortDirection = request.sortDirection() != null ? request.sortDirection() : "ASC";
    Playlist playlist =
        createUseCase.create(new CreatePlaylistCommand(request.name(), sortField, sortDirection));
    return Response.status(Response.Status.CREATED).entity(PlaylistResponse.from(playlist)).build();
  }

  @PUT
  @Path("/{id}")
  @Consumes(MediaType.APPLICATION_JSON)
  public Response update(
      @PathParam("id") final UUID id, @Valid final UpdatePlaylistRequest request) {
    String sortField = request.sortField() != null ? request.sortField() : "DEFAULT";
    String sortDirection = request.sortDirection() != null ? request.sortDirection() : "ASC";
    return updateUseCase
        .update(new UpdatePlaylistCommand(id, request.name(), sortField, sortDirection))
        .map(PlaylistResponse::from)
        .map(Response::ok)
        .orElse(Response.status(Response.Status.NOT_FOUND))
        .build();
  }

  @DELETE
  @Path("/{id}")
  public Response delete(@PathParam("id") final UUID id) {
    try {
      boolean deleted = deleteUseCase.delete(id);
      return deleted
          ? Response.noContent().build()
          : Response.status(Response.Status.NOT_FOUND).build();
    } catch (IllegalStateException e) {
      return Response.status(Response.Status.CONFLICT).entity(e.getMessage()).build();
    }
  }

  // ── Item endpoints ────────────────────────────────────────────────────────

  @GET
  @Path("/{id}/items")
  public Response getItems(@PathParam("id") final UUID id) {
    return getUseCase
        .findById(id)
        .map(
            playlist -> {
              if (PlaylistType.DIRECTORY_BASED.equals(playlist.getType())) {
                List<ScannedFile> files = getDirItemsUseCase.getDirectoryItems(id);
                List<PlaylistItemResponse> responses =
                    files.stream().map(PlaylistItemResponse::fromDirectoryFile).toList();
                return Response.ok(responses).build();
              } else {
                List<PlaylistItem> items = getItemsUseCase.getItems(id);
                List<MediaFileInfo> infos = getItemsUseCase.resolveMediaFileInfos(items);
                Map<UUID, MediaFileInfo> infoMap =
                    infos.stream().collect(Collectors.toMap(MediaFileInfo::id, i -> i));

                // Build a lookup for playlist names (for PLAYLIST-type items)
                Map<UUID, String> playlistNames =
                    listPlaylistsUseCase.listAll().stream()
                        .collect(
                            Collectors.toMap(
                                p -> p.getId().getValue(), p -> p.getName().getValue()));

                List<PlaylistItemResponse> responses = new ArrayList<>();
                for (PlaylistItem item : items) {
                  if (ItemType.MEDIA_FILE.equals(item.getItemType())) {
                    responses.add(PlaylistItemResponse.fromMediaFileItem(item, infoMap));
                  } else {
                    String name =
                        playlistNames.getOrDefault(
                            item.getIncludedPlaylistId().getValue(), "Unknown playlist");
                    responses.add(PlaylistItemResponse.fromPlaylistRefItem(item, name));
                  }
                }
                return Response.ok(responses).build();
              }
            })
        .orElse(Response.status(Response.Status.NOT_FOUND).build());
  }

  @GET
  @Path("/{id}/resolved")
  public Response getResolvedItems(@PathParam("id") final UUID id) {
    if (getUseCase.findById(id).isEmpty()) {
      return Response.status(Response.Status.NOT_FOUND).build();
    }
    List<ResolvedPlaylistItem> items = resolveUseCase.resolve(id);
    List<ResolvedPlaylistItemResponse> response =
        items.stream().map(ResolvedPlaylistItemResponse::from).toList();
    return Response.ok(response).build();
  }

  @POST
  @Path("/{id}/items")
  @Consumes(MediaType.APPLICATION_JSON)
  public Response addItem(
      @PathParam("id") final UUID id, @Valid final AddPlaylistItemRequest request) {
    try {
      PlaylistItem item =
          addItemUseCase.addItem(
              new AddPlaylistItemCommand(
                  id, request.itemType(), request.mediaFileId(), request.includedPlaylistId()));
      Playlist playlist = getUseCase.findById(id).orElseThrow();
      Map<UUID, MediaFileInfo> infoMap = Map.of();
      if (ItemType.MEDIA_FILE.equals(item.getItemType())) {
        infoMap = Map.of(); // info resolved on item listing
      }
      String playlistName = null;
      if (ItemType.PLAYLIST.equals(item.getItemType())) {
        playlistName =
            getUseCase
                .findById(item.getIncludedPlaylistId().getValue())
                .map(p -> p.getName().getValue())
                .orElse("Unknown playlist");
      }
      PlaylistItemResponse response =
          ItemType.MEDIA_FILE.equals(item.getItemType())
              ? PlaylistItemResponse.fromMediaFileItem(item, infoMap)
              : PlaylistItemResponse.fromPlaylistRefItem(item, playlistName);
      return Response.status(Response.Status.CREATED).entity(response).build();
    } catch (IllegalArgumentException e) {
      return Response.status(Response.Status.BAD_REQUEST).entity(e.getMessage()).build();
    } catch (IllegalStateException e) {
      return Response.status(Response.Status.CONFLICT).entity(e.getMessage()).build();
    }
  }

  @DELETE
  @Path("/{id}/items/{itemId}")
  public Response removeItem(
      @PathParam("id") final UUID id, @PathParam("itemId") final UUID itemId) {
    boolean removed = removeItemUseCase.removeItem(id, itemId);
    return removed
        ? Response.noContent().build()
        : Response.status(Response.Status.NOT_FOUND).build();
  }

  @PUT
  @Path("/{id}/items/order")
  @Consumes(MediaType.APPLICATION_JSON)
  public Response reorder(
      @PathParam("id") final UUID id, final ReorderPlaylistItemsRequest request) {
    try {
      reorderUseCase.reorder(id, request.orderedItemIds());
      return Response.noContent().build();
    } catch (IllegalArgumentException e) {
      return Response.status(Response.Status.BAD_REQUEST).entity(e.getMessage()).build();
    }
  }
}
