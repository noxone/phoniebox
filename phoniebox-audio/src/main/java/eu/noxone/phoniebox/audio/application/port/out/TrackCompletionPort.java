package eu.noxone.phoniebox.audio.application.port.out;

import java.util.UUID;

/**
 * Secondary port: notified when a track finishes playing to its natural end (i.e. not stopped by
 * the user). Implement this in the application assembly to chain playlist auto-advance.
 */
public interface TrackCompletionPort {

  void onTrackCompleted(String kind, UUID trackId);
}
