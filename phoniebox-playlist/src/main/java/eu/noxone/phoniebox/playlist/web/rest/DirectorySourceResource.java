package eu.noxone.phoniebox.playlist.web.rest;

import eu.noxone.phoniebox.playlist.application.port.in.ConfigureDirectorySourceCommand;
import eu.noxone.phoniebox.playlist.application.port.in.ConfigureDirectorySourceUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.DeleteDirectorySourceUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.GetDirectorySourceUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.ListDirectorySourcesUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.ScanDirectorySourceUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.UpdateDirectorySourceCommand;
import eu.noxone.phoniebox.playlist.application.port.in.UpdateDirectorySourceUseCase;
import eu.noxone.phoniebox.playlist.domain.model.playlist.Playlist;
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
import java.util.List;
import java.util.UUID;

@Path("/api/directory-sources")
@Produces(MediaType.APPLICATION_JSON)
public class DirectorySourceResource {

  private final ConfigureDirectorySourceUseCase configureUseCase;
  private final UpdateDirectorySourceUseCase updateUseCase;
  private final GetDirectorySourceUseCase getUseCase;
  private final ListDirectorySourcesUseCase listUseCase;
  private final DeleteDirectorySourceUseCase deleteUseCase;
  private final ScanDirectorySourceUseCase scanUseCase;

  @Inject
  public DirectorySourceResource(
      final ConfigureDirectorySourceUseCase configureUseCase,
      final UpdateDirectorySourceUseCase updateUseCase,
      final GetDirectorySourceUseCase getUseCase,
      final ListDirectorySourcesUseCase listUseCase,
      final DeleteDirectorySourceUseCase deleteUseCase,
      final ScanDirectorySourceUseCase scanUseCase) {
    this.configureUseCase = configureUseCase;
    this.updateUseCase = updateUseCase;
    this.getUseCase = getUseCase;
    this.listUseCase = listUseCase;
    this.deleteUseCase = deleteUseCase;
    this.scanUseCase = scanUseCase;
  }

  @GET
  public List<DirectorySourceResponse> listAll() {
    return listUseCase.listAll().stream().map(DirectorySourceResponse::from).toList();
  }

  @GET
  @Path("/{id}")
  public Response findById(@PathParam("id") final UUID id) {
    return getUseCase
        .findById(id)
        .map(DirectorySourceResponse::from)
        .map(Response::ok)
        .orElse(Response.status(Response.Status.NOT_FOUND))
        .build();
  }

  @POST
  @Consumes(MediaType.APPLICATION_JSON)
  public Response configure(@Valid final ConfigureDirectorySourceRequest request) {
    var source =
        configureUseCase.configure(
            new ConfigureDirectorySourceCommand(
                request.name(), request.path(), request.scanMode()));
    return Response.status(Response.Status.CREATED)
        .entity(DirectorySourceResponse.from(source))
        .build();
  }

  @PUT
  @Path("/{id}")
  @Consumes(MediaType.APPLICATION_JSON)
  public Response update(
      @PathParam("id") final UUID id, @Valid final ConfigureDirectorySourceRequest request) {
    return updateUseCase
        .update(
            new UpdateDirectorySourceCommand(
                id, request.name(), request.path(), request.scanMode()))
        .map(DirectorySourceResponse::from)
        .map(Response::ok)
        .orElse(Response.status(Response.Status.NOT_FOUND))
        .build();
  }

  @DELETE
  @Path("/{id}")
  public Response delete(@PathParam("id") final UUID id) {
    boolean deleted = deleteUseCase.delete(id);
    return deleted
        ? Response.noContent().build()
        : Response.status(Response.Status.NOT_FOUND).build();
  }

  @POST
  @Path("/{id}/scan")
  public Response scan(@PathParam("id") final UUID id) {
    try {
      List<Playlist> created = scanUseCase.scan(id);
      List<PlaylistResponse> responses = created.stream().map(PlaylistResponse::from).toList();
      return Response.ok(responses).build();
    } catch (IllegalArgumentException e) {
      return Response.status(Response.Status.NOT_FOUND).entity(e.getMessage()).build();
    }
  }
}
