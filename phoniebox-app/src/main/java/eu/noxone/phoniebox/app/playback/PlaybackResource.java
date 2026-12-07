package eu.noxone.phoniebox.app.playback;

import eu.noxone.phoniebox.app.playback.PlaylistPlaybackOrchestrator.PlaylistContext;
import eu.noxone.phoniebox.audio.application.PlaybackState;
import eu.noxone.phoniebox.audio.application.port.in.PlaybackControlUseCase;
import eu.noxone.phoniebox.playlist.application.port.in.ResolvedPlaylistItem;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.UUID;

/**
 * Combined playback endpoint that merges audio state with playlist context.
 *
 * <pre>
 * GET  /api/playback                    → current audio + playlist state
 * POST /api/playback/next               → advance to next playlist track
 * POST /api/playback/previous           → go back to previous playlist track
 * POST /api/playback/playlists/{id}     → start playing playlist {id}
 * </pre>
 */
@Path("/api/playback")
@Produces(MediaType.APPLICATION_JSON)
public class PlaybackResource {

  private final PlaybackControlUseCase control;
  private final PlaylistPlaybackOrchestrator orchestrator;

  @Inject
  public PlaybackResource(
      final PlaybackControlUseCase control, final PlaylistPlaybackOrchestrator orchestrator) {
    this.control = control;
    this.orchestrator = orchestrator;
  }

  @GET
  public PlaybackResponse getState() {
    return PlaybackResponse.of(control.getState(), orchestrator.getContext());
  }

  @POST
  @Path("/playlists/{id}")
  public Response startPlaylist(@PathParam("id") final UUID id) {
    try {
      PlaybackState state = orchestrator.startPlaylist(id);
      return Response.ok(PlaybackResponse.of(state, orchestrator.getContext())).build();
    } catch (IllegalArgumentException e) {
      return Response.status(Response.Status.NOT_FOUND).entity(e.getMessage()).build();
    } catch (IllegalStateException e) {
      return Response.status(Response.Status.CONFLICT).entity(e.getMessage()).build();
    }
  }

  @GET
  @Path("/tracks")
  public List<ResolvedTrackResponse> getTracks() {
    return orchestrator.getResolvedTracks().stream().map(ResolvedTrackResponse::from).toList();
  }

  @POST
  @Path("/next")
  public Response next() {
    try {
      PlaybackState state = orchestrator.next();
      return Response.ok(PlaybackResponse.of(state, orchestrator.getContext())).build();
    } catch (IllegalStateException e) {
      return Response.status(Response.Status.CONFLICT).entity(e.getMessage()).build();
    }
  }

  @POST
  @Path("/previous")
  public Response previous() {
    try {
      PlaybackState state = orchestrator.previous();
      return Response.ok(PlaybackResponse.of(state, orchestrator.getContext())).build();
    } catch (IllegalStateException e) {
      return Response.status(Response.Status.CONFLICT).entity(e.getMessage()).build();
    }
  }

  public record ResolvedTrackResponse(
      String itemType,
      UUID mediaFileId,
      String fileName,
      String trackTitle,
      String trackArtist,
      Integer durationSeconds,
      String sourcePlaylistName,
      int outerItemIndex) {

    static ResolvedTrackResponse from(final ResolvedPlaylistItem item) {
      return new ResolvedTrackResponse(
          item.itemType(),
          item.mediaFileId(),
          item.fileName(),
          item.trackTitle(),
          item.trackArtist(),
          item.durationSeconds(),
          item.sourcePlaylistName(),
          item.outerItemIndex());
    }
  }

  public record PlaybackResponse(
      String status,
      String currentTrackKind,
      UUID currentTrackId,
      UUID currentPlaylistId,
      String currentPlaylistName,
      Integer currentPlaylistPosition,
      Integer playlistSize,
      boolean hasPrevious,
      boolean hasNext) {

    static PlaybackResponse of(final PlaybackState audio, final PlaylistContext ctx) {
      return new PlaybackResponse(
          audio.status().name(),
          audio.currentTrackKind(),
          audio.currentTrackId(),
          ctx != null ? ctx.playlistId() : null,
          ctx != null ? ctx.playlistName() : null,
          ctx != null ? ctx.position() : null,
          ctx != null ? ctx.size() : null,
          ctx != null && ctx.hasPrevious(),
          ctx != null && ctx.hasNext());
    }
  }
}
