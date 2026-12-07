export type PlaylistType = 'MODIFIABLE' | 'DIRECTORY_BASED'
export type SortField = 'DEFAULT' | 'DATE' | 'TITLE' | 'ARTIST' | 'ALBUM' | 'SIZE' | 'LENGTH'
export type SortDirection = 'ASC' | 'DESC'
export type PlaylistItemType = 'MEDIA_FILE' | 'PLAYLIST' | 'DIRECTORY_FILE'

export interface Playlist {
  id: string
  name: string
  type: PlaylistType
  sortField: SortField
  sortDirection: SortDirection
  sourceId: string | null
  sourcePath: string | null
}

export interface PlaylistItem {
  itemId: string | null
  position: number | null
  itemType: PlaylistItemType
  // MEDIA_FILE fields
  mediaFileId?: string
  fileName?: string
  trackTitle?: string
  trackArtist?: string
  trackAlbum?: string
  sizeInBytes?: number
  durationSeconds?: number
  uploadedAt?: string
  // PLAYLIST reference fields
  includedPlaylistId?: string
  includedPlaylistName?: string
  // DIRECTORY_FILE fields
  filePath?: string
}

export interface CreatePlaylistPayload {
  name: string
  sortField?: SortField
  sortDirection?: SortDirection
}

export interface UpdatePlaylistPayload {
  name: string
  sortField?: SortField
  sortDirection?: SortDirection
}

export interface AddPlaylistItemPayload {
  itemType: 'MEDIA_FILE' | 'PLAYLIST'
  mediaFileId?: string
  includedPlaylistId?: string
}

export async function listPlaylists(): Promise<Playlist[]> {
  const res = await fetch('/api/playlists')
  if (!res.ok) throw new Error(`Failed to list playlists: ${res.status}`)
  return res.json()
}

export async function getPlaylist(id: string): Promise<Playlist> {
  const res = await fetch(`/api/playlists/${id}`)
  if (!res.ok) throw new Error(`Failed to get playlist: ${res.status}`)
  return res.json()
}

export async function createPlaylist(payload: CreatePlaylistPayload): Promise<Playlist> {
  const res = await fetch('/api/playlists', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!res.ok) throw new Error(`Failed to create playlist: ${res.status}`)
  return res.json()
}

export async function updatePlaylist(id: string, payload: UpdatePlaylistPayload): Promise<Playlist> {
  const res = await fetch(`/api/playlists/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!res.ok) throw new Error(`Failed to update playlist: ${res.status}`)
  return res.json()
}

export async function deletePlaylist(id: string): Promise<void> {
  const res = await fetch(`/api/playlists/${id}`, { method: 'DELETE' })
  if (!res.ok) throw new Error(`Failed to delete playlist: ${res.status}`)
}

export async function getPlaylistItems(id: string): Promise<PlaylistItem[]> {
  const res = await fetch(`/api/playlists/${id}/items`)
  if (!res.ok) throw new Error(`Failed to get playlist items: ${res.status}`)
  return res.json()
}

export async function addPlaylistItem(id: string, payload: AddPlaylistItemPayload): Promise<PlaylistItem> {
  const res = await fetch(`/api/playlists/${id}/items`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!res.ok) {
    const msg = await res.text()
    throw new Error(msg || `Failed to add playlist item: ${res.status}`)
  }
  return res.json()
}

export async function removePlaylistItem(playlistId: string, itemId: string): Promise<void> {
  const res = await fetch(`/api/playlists/${playlistId}/items/${itemId}`, { method: 'DELETE' })
  if (!res.ok) throw new Error(`Failed to remove playlist item: ${res.status}`)
}

export async function reorderPlaylistItems(playlistId: string, orderedItemIds: string[]): Promise<void> {
  const res = await fetch(`/api/playlists/${playlistId}/items/order`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ orderedItemIds }),
  })
  if (!res.ok) throw new Error(`Failed to reorder playlist items: ${res.status}`)
}

export interface ResolvedPlaylistItem {
  itemType: 'MEDIA_FILE' | 'DIRECTORY_FILE'
  mediaFileId: string | null
  fileName: string
  trackTitle: string | null
  trackArtist: string | null
  durationSeconds: number | null
  sourcePlaylistName: string | null
  outerItemIndex: number
}

export async function getResolvedPlaylistItems(id: string): Promise<ResolvedPlaylistItem[]> {
  const res = await fetch(`/api/playlists/${id}/resolved`)
  if (!res.ok) throw new Error(`Failed to get resolved playlist items: ${res.status}`)
  return res.json()
}
