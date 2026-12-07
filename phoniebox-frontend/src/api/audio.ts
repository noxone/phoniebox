const AUDIO_BASE = '/api/audio/playback'
const PLAYBACK_BASE = '/api/playback'

export type PlaybackStatus = 'IDLE' | 'PLAYING' | 'PAUSED'

export interface PlaybackState {
  status: PlaybackStatus
  currentTrackKind: string | null
  currentTrackId: string | null
  currentPlaylistId: string | null
  currentPlaylistName: string | null
  currentPlaylistPosition: number | null
  playlistSize: number | null
  hasPrevious: boolean
  hasNext: boolean
}

export const IDLE_STATE: PlaybackState = {
  status: 'IDLE',
  currentTrackKind: null,
  currentTrackId: null,
  currentPlaylistId: null,
  currentPlaylistName: null,
  currentPlaylistPosition: null,
  playlistSize: null,
  hasPrevious: false,
  hasNext: false,
}

async function audioPost(path: string): Promise<PlaybackState> {
  const res = await fetch(`${AUDIO_BASE}${path}`, { method: 'POST' })
  if (!res.ok) throw new Error(`Audio API error: ${res.status}`)
  // Audio-only response — merge into full state shape
  const audio = await res.json()
  return { ...IDLE_STATE, ...audio }
}

async function playbackPost(path: string): Promise<PlaybackState> {
  const res = await fetch(`${PLAYBACK_BASE}${path}`, { method: 'POST' })
  if (!res.ok) {
    const msg = await res.text().catch(() => res.statusText)
    throw new Error(msg || `Playback API error: ${res.status}`)
  }
  return res.json()
}

/** Polls the combined audio + playlist state. */
export async function getPlaybackState(): Promise<PlaybackState> {
  const res = await fetch(PLAYBACK_BASE)
  if (!res.ok) throw new Error(`Playback API error: ${res.status}`)
  return res.json()
}

/** Select a source and start playing immediately. */
export async function playTrack(kind: string, id: string): Promise<PlaybackState> {
  return audioPost(`/play/${kind}/${id}`)
}

/** Resume the currently selected source. */
export async function resumePlayback(): Promise<PlaybackState> {
  return audioPost('/play')
}

/** Pause the currently playing source. */
export async function pausePlayback(): Promise<PlaybackState> {
  return audioPost('/pause')
}

/** Stop playback and clear the current source. */
export async function stopPlayback(): Promise<PlaybackState> {
  return audioPost('/stop')
}

export interface ResolvedTrack {
  itemType: string
  mediaFileId: string | null
  fileName: string
  trackTitle: string | null
  trackArtist: string | null
  durationSeconds: number | null
  sourcePlaylistName: string | null
  outerItemIndex: number
}

export async function getPlaybackTracks(): Promise<ResolvedTrack[]> {
  const res = await fetch(`${PLAYBACK_BASE}/tracks`)
  if (!res.ok) throw new Error(`Playback API error: ${res.status}`)
  return res.json()
}

/** Start playing a playlist from its first item. */
export async function playPlaylist(playlistId: string): Promise<PlaybackState> {
  return playbackPost(`/playlists/${playlistId}`)
}

/** Advance to the next track in the active playlist. */
export async function playNextTrack(): Promise<PlaybackState> {
  return playbackPost('/next')
}

/** Go back to the previous track in the active playlist. */
export async function playPreviousTrack(): Promise<PlaybackState> {
  return playbackPost('/previous')
}

const VOLUME_BASE = '/api/audio/volume'

export async function getVolume(): Promise<number> {
  const res = await fetch(VOLUME_BASE)
  if (!res.ok) throw new Error(`Audio API error: ${res.status}`)
  const data: { volume: number } = await res.json()
  return data.volume
}

export async function setVolume(volume: number): Promise<number> {
  const res = await fetch(VOLUME_BASE, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ volume }),
  })
  if (!res.ok) throw new Error(`Audio API error: ${res.status}`)
  const data: { volume: number } = await res.json()
  return data.volume
}

const MAX_VOLUME_BASE = '/api/audio/max-volume'

export async function getMaxVolume(): Promise<number> {
  const res = await fetch(MAX_VOLUME_BASE)
  if (!res.ok) throw new Error(`Audio API error: ${res.status}`)
  const data: { maxVolume: number } = await res.json()
  return data.maxVolume
}

export async function setMaxVolume(maxVolume: number): Promise<number> {
  const res = await fetch(MAX_VOLUME_BASE, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ maxVolume }),
  })
  if (!res.ok) throw new Error(`Audio API error: ${res.status}`)
  const data: { maxVolume: number } = await res.json()
  return data.maxVolume
}
