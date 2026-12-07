<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, computed } from 'vue'
import {
  listPlaylists, createPlaylist, updatePlaylist, deletePlaylist,
  getPlaylistItems, addPlaylistItem, removePlaylistItem, reorderPlaylistItems,
  getResolvedPlaylistItems,
  type Playlist, type PlaylistItem, type ResolvedPlaylistItem, type SortField, type SortDirection,
} from '@/api/playlists'
import {
  listDirectorySources, configureDirectorySource, updateDirectorySource,
  deleteDirectorySource, scanDirectorySource, type DirectorySource,
} from '@/api/directorySources'
import { listMediaFiles, type MediaFile } from '@/api/media'
import { getPlaybackState, playPlaylist, getPlaybackTracks, type PlaybackState, type ResolvedTrack } from '@/api/audio'

const playlists = ref<Playlist[]>([])
const selectedPlaylist = ref<Playlist | null>(null)
const playlistItems = ref<PlaylistItem[]>([])
const mediaFiles = ref<MediaFile[]>([])
const directorySources = ref<DirectorySource[]>([])

const loading = ref(false)
const itemsLoading = ref(false)
const error = ref<string | null>(null)
const itemError = ref<string | null>(null)
const playbackState = ref<PlaybackState | null>(null)
const playingPlaylistId = ref<string | null>(null)
const resolvedTracks = ref<ResolvedTrack[]>([])
type EditorRow =
  | { kind: 'top-file'; outerIdx: number; resolved: ResolvedPlaylistItem }
  | { kind: 'playlist-ref'; outerIdx: number; rawItem: PlaylistItem }
  | { kind: 'nested-file'; outerIdx: number; resolved: ResolvedPlaylistItem }
const editorRows = ref<EditorRow[]>([])
let playbackPollTimer: ReturnType<typeof setInterval> | null = null

const showCreatePlaylist = ref(false)
const createForm = reactive({ name: '', sortField: 'DEFAULT' as SortField, sortDirection: 'ASC' as SortDirection })
const creating = ref(false)

const editingPlaylist = ref<Playlist | null>(null)
const editPlaylistForm = reactive({ name: '', sortField: 'DEFAULT' as SortField, sortDirection: 'ASC' as SortDirection })
const savingPlaylist = ref(false)

const showAddItem = ref(false)
const addItemType = ref<'MEDIA_FILE' | 'PLAYLIST'>('MEDIA_FILE')
const addItemMediaFileId = ref('')
const addItemPlaylistId = ref('')
const addingItem = ref(false)
const addItemError = ref<string | null>(null)

const showDirSources = ref(false)
const showCreateDirSource = ref(false)
const createDirSourceForm = reactive({ name: '', path: '', scanMode: 'SINGLE_PLAYLIST' as 'SINGLE_PLAYLIST' | 'MULTI_PLAYLIST' })
const creatingDirSource = ref(false)
const editingDirSource = ref<DirectorySource | null>(null)
const editDirSourceForm = reactive({ name: '', path: '', scanMode: 'SINGLE_PLAYLIST' as 'SINGLE_PLAYLIST' | 'MULTI_PLAYLIST' })
const savingDirSource = ref(false)
const scanningId = ref<string | null>(null)
const dirSourceError = ref<string | null>(null)

const sortFieldOptions: SortField[] = ['DEFAULT', 'DATE', 'TITLE', 'ARTIST', 'ALBUM', 'SIZE', 'LENGTH']

async function load() {
  loading.value = true
  error.value = null
  try {
    const [pl, mf, ds] = await Promise.all([listPlaylists(), listMediaFiles(), listDirectorySources()])
    playlists.value = pl
    mediaFiles.value = mf
    directorySources.value = ds
  } catch (e) {
    error.value = String(e)
  } finally {
    loading.value = false
  }
}

async function loadEditorRows(id: string) {
  const resolved = await getResolvedPlaylistItems(id)
  const rows: EditorRow[] = []
  playlistItems.value.forEach((raw, outerIdx) => {
    if (raw.itemType === 'MEDIA_FILE') {
      const res = resolved.find(r => r.outerItemIndex === outerIdx)
      if (res) rows.push({ kind: 'top-file', outerIdx, resolved: res })
    } else if (raw.itemType === 'PLAYLIST') {
      rows.push({ kind: 'playlist-ref', outerIdx, rawItem: raw })
      resolved
        .filter(r => r.outerItemIndex === outerIdx)
        .forEach(res => rows.push({ kind: 'nested-file', outerIdx, resolved: res }))
    }
  })
  editorRows.value = rows
}

async function selectPlaylist(pl: Playlist) {
  selectedPlaylist.value = pl
  showAddItem.value = false
  itemError.value = null
  itemsLoading.value = true
  try {
    playlistItems.value = await getPlaylistItems(pl.id)
    await loadEditorRows(pl.id)
  } catch (e) {
    itemError.value = String(e)
  } finally {
    itemsLoading.value = false
  }
}

function openCreatePlaylist() {
  createForm.name = ''
  createForm.sortField = 'DEFAULT'
  createForm.sortDirection = 'ASC'
  showCreatePlaylist.value = true
}

async function submitCreatePlaylist() {
  if (!createForm.name.trim() || creating.value) return
  creating.value = true
  error.value = null
  try {
    const pl = await createPlaylist({ name: createForm.name.trim(), sortField: createForm.sortField, sortDirection: createForm.sortDirection })
    playlists.value.push(pl)
    showCreatePlaylist.value = false
    await selectPlaylist(pl)
  } catch (e) {
    error.value = String(e)
  } finally {
    creating.value = false
  }
}

function openEditPlaylist(pl: Playlist) {
  editingPlaylist.value = pl
  editPlaylistForm.name = pl.name
  editPlaylistForm.sortField = pl.sortField
  editPlaylistForm.sortDirection = pl.sortDirection
}

async function submitEditPlaylist() {
  if (!editingPlaylist.value || !editPlaylistForm.name.trim() || savingPlaylist.value) return
  savingPlaylist.value = true
  error.value = null
  try {
    const updated = await updatePlaylist(editingPlaylist.value.id, {
      name: editPlaylistForm.name.trim(),
      sortField: editPlaylistForm.sortField,
      sortDirection: editPlaylistForm.sortDirection,
    })
    const idx = playlists.value.findIndex(p => p.id === updated.id)
    if (idx !== -1) playlists.value[idx] = updated
    if (selectedPlaylist.value?.id === updated.id) {
      selectedPlaylist.value = updated
      playlistItems.value = await getPlaylistItems(updated.id)
    }
    editingPlaylist.value = null
  } catch (e) {
    error.value = String(e)
  } finally {
    savingPlaylist.value = false
  }
}

async function removePlaylist(pl: Playlist) {
  if (!confirm(`Delete playlist "${pl.name}"?`)) return
  try {
    await deletePlaylist(pl.id)
    playlists.value = playlists.value.filter(p => p.id !== pl.id)
    if (selectedPlaylist.value?.id === pl.id) {
      selectedPlaylist.value = null
      playlistItems.value = []
    }
  } catch (e) {
    error.value = String(e)
  }
}

function openAddItem() {
  addItemType.value = 'MEDIA_FILE'
  addItemMediaFileId.value = mediaFiles.value[0]?.id ?? ''
  addItemPlaylistId.value = ''
  addItemError.value = null
  showAddItem.value = true
}

async function submitAddItem() {
  if (!selectedPlaylist.value || addingItem.value) return
  addingItem.value = true
  addItemError.value = null
  try {
    const payload = addItemType.value === 'MEDIA_FILE'
      ? { itemType: 'MEDIA_FILE' as const, mediaFileId: addItemMediaFileId.value }
      : { itemType: 'PLAYLIST' as const, includedPlaylistId: addItemPlaylistId.value }
    const item = await addPlaylistItem(selectedPlaylist.value.id, payload)
    playlistItems.value.push(item)
    await loadEditorRows(selectedPlaylist.value.id)
    showAddItem.value = false
  } catch (e) {
    addItemError.value = String(e)
  } finally {
    addingItem.value = false
  }
}

async function removeItem(item: PlaylistItem) {
  if (!selectedPlaylist.value || !item.itemId) return
  try {
    await removePlaylistItem(selectedPlaylist.value.id, item.itemId)
    playlistItems.value = playlistItems.value.filter(i => i.itemId !== item.itemId)
    playlistItems.value.forEach((i, idx) => { i.position = idx })
    await loadEditorRows(selectedPlaylist.value.id)
  } catch (e) {
    itemError.value = String(e)
  }
}

async function moveItem(idx: number, direction: -1 | 1) {
  if (!selectedPlaylist.value) return
  const newIdx = idx + direction
  if (newIdx < 0 || newIdx >= playlistItems.value.length) return
  const items = [...playlistItems.value]
  ;[items[idx], items[newIdx]] = [items[newIdx], items[idx]]
  playlistItems.value = items
  const orderedIds = items.map(i => i.itemId).filter((id): id is string => id !== null)
  try {
    await reorderPlaylistItems(selectedPlaylist.value.id, orderedIds)
    playlistItems.value.forEach((i, pos) => { i.position = pos })
  } catch (e) {
    itemError.value = String(e)
    playlistItems.value = await getPlaylistItems(selectedPlaylist.value.id)
  }
  await loadEditorRows(selectedPlaylist.value.id)
}

function openCreateDirSource() {
  createDirSourceForm.name = ''
  createDirSourceForm.path = ''
  createDirSourceForm.scanMode = 'SINGLE_PLAYLIST'
  dirSourceError.value = null
  showCreateDirSource.value = true
}

async function submitCreateDirSource() {
  if (!createDirSourceForm.name.trim() || !createDirSourceForm.path.trim() || creatingDirSource.value) return
  creatingDirSource.value = true
  dirSourceError.value = null
  try {
    const ds = await configureDirectorySource({
      name: createDirSourceForm.name.trim(),
      path: createDirSourceForm.path.trim(),
      scanMode: createDirSourceForm.scanMode,
    })
    directorySources.value.push(ds)
    showCreateDirSource.value = false
  } catch (e) {
    dirSourceError.value = String(e)
  } finally {
    creatingDirSource.value = false
  }
}

function openEditDirSource(ds: DirectorySource) {
  editingDirSource.value = ds
  editDirSourceForm.name = ds.name
  editDirSourceForm.path = ds.path
  editDirSourceForm.scanMode = ds.scanMode
  dirSourceError.value = null
}

async function submitEditDirSource() {
  if (!editingDirSource.value || savingDirSource.value) return
  savingDirSource.value = true
  dirSourceError.value = null
  try {
    const updated = await updateDirectorySource(editingDirSource.value.id, {
      name: editDirSourceForm.name.trim(),
      path: editDirSourceForm.path.trim(),
      scanMode: editDirSourceForm.scanMode,
    })
    const idx = directorySources.value.findIndex(d => d.id === updated.id)
    if (idx !== -1) directorySources.value[idx] = updated
    editingDirSource.value = null
  } catch (e) {
    dirSourceError.value = String(e)
  } finally {
    savingDirSource.value = false
  }
}

async function removeDirSource(ds: DirectorySource) {
  if (!confirm(`Delete directory source "${ds.name}"? This will also delete its playlists.`)) return
  try {
    await deleteDirectorySource(ds.id)
    directorySources.value = directorySources.value.filter(d => d.id !== ds.id)
    playlists.value = playlists.value.filter(p => p.sourceId !== ds.id)
    if (selectedPlaylist.value?.sourceId === ds.id) {
      selectedPlaylist.value = null
      playlistItems.value = []
    }
  } catch (e) {
    dirSourceError.value = String(e)
  }
}

async function scan(ds: DirectorySource) {
  if (scanningId.value) return
  scanningId.value = ds.id
  dirSourceError.value = null
  try {
    await scanDirectorySource(ds.id)
    playlists.value = await listPlaylists()
    if (selectedPlaylist.value?.sourceId === ds.id) {
      const refreshed = playlists.value.find(p => p.id === selectedPlaylist.value!.id)
      if (refreshed) await selectPlaylist(refreshed)
    }
  } catch (e) {
    dirSourceError.value = String(e)
  } finally {
    scanningId.value = null
  }
}

function itemLabel(item: PlaylistItem): string {
  if (item.itemType === 'MEDIA_FILE') return item.trackTitle ?? item.fileName ?? '—'
  if (item.itemType === 'PLAYLIST') return item.includedPlaylistName ?? item.includedPlaylistId ?? '—'
  return item.filePath ?? '—'
}

function itemSubLabel(item: PlaylistItem): string {
  if (item.itemType === 'MEDIA_FILE') {
    return [item.trackArtist, item.trackAlbum].filter(Boolean).join(' · ') || (item.fileName ?? '')
  }
  if (item.itemType === 'PLAYLIST') return 'Playlist reference'
  return 'Directory file'
}

function formatDuration(seconds: number | undefined): string {
  if (seconds == null) return ''
  const m = Math.floor(seconds / 60)
  const s = seconds % 60
  return `${m}:${String(s).padStart(2, '0')}`
}

const addablePlaylistItems = computed(() =>
  playlists.value.filter(p => p.id !== selectedPlaylist.value?.id)
)

const isPlayingSelected = computed(() =>
  !!playbackState.value?.currentPlaylistId &&
  playbackState.value.currentPlaylistId === selectedPlaylist.value?.id
)

async function refreshPlaybackState() {
  try {
    playbackState.value = await getPlaybackState()
    playingPlaylistId.value = playbackState.value.currentPlaylistId
    if (isPlayingSelected.value) {
      resolvedTracks.value = await getPlaybackTracks()
    } else {
      resolvedTracks.value = []
    }
  } catch {
    // silently ignore
  }
}

async function startPlaylistPlayback(pl: Playlist) {
  error.value = null
  try {
    playbackState.value = await playPlaylist(pl.id)
    playingPlaylistId.value = pl.id
  } catch (e) {
    error.value = String(e)
  }
}

onMounted(async () => {
  await Promise.all([load(), refreshPlaybackState()])
  playbackPollTimer = setInterval(refreshPlaybackState, 2000)
})

onUnmounted(() => {
  if (playbackPollTimer !== null) clearInterval(playbackPollTimer)
})
</script>

<template>
  <div class="flex flex-col h-full">
    <div class="flex items-center justify-between mb-6">
      <h2 class="text-2xl font-semibold">Playlists</h2>
      <button
        class="px-4 py-2 bg-indigo-600 hover:bg-indigo-500 rounded-lg text-sm font-medium transition-colors"
        @click="openCreatePlaylist"
      >
        New playlist
      </button>
    </div>

    <p v-if="error" class="mb-4 p-3 bg-red-900/40 border border-red-700 rounded-lg text-red-300 text-sm">
      {{ error }}
    </p>

    <div v-if="loading" class="text-gray-400 text-sm">Loading…</div>

    <div v-else class="flex gap-6 flex-1 min-h-0">
      <!-- Left: playlist list + directory sources -->
      <div class="w-72 shrink-0 flex flex-col gap-1 overflow-y-auto">
        <div
          v-for="pl in playlists"
          :key="pl.id"
          class="flex items-center gap-2 px-3 py-2 rounded-lg cursor-pointer transition-colors group"
          :class="selectedPlaylist?.id === pl.id ? 'bg-indigo-600' : 'hover:bg-gray-800'"
          @click="selectPlaylist(pl)"
        >
          <!-- Now-playing indicator -->
          <span
            v-if="playingPlaylistId === pl.id"
            class="shrink-0 text-indigo-300"
            title="Now playing"
          >
            <svg xmlns="http://www.w3.org/2000/svg" class="w-3 h-3" viewBox="0 0 24 24" fill="currentColor">
              <polygon points="5,3 19,12 5,21"/>
            </svg>
          </span>

          <div class="flex-1 min-w-0">
            <div class="text-sm font-medium truncate" :class="selectedPlaylist?.id === pl.id ? 'text-white' : 'text-gray-200'">
              {{ pl.name }}
            </div>
            <div class="text-xs truncate" :class="selectedPlaylist?.id === pl.id ? 'text-indigo-200' : 'text-gray-500'">
              {{ pl.type === 'DIRECTORY_BASED' ? 'Auto · ' : '' }}{{ pl.sortField }} {{ pl.sortDirection }}
            </div>
          </div>

          <div class="flex gap-0.5 shrink-0" @click.stop>
            <!-- Play button -->
            <button
              class="p-1 rounded transition-colors"
              :class="playingPlaylistId === pl.id
                ? 'text-indigo-400'
                : 'text-gray-500 opacity-0 group-hover:opacity-100 hover:text-green-400 hover:bg-gray-700'"
              :title="playingPlaylistId === pl.id ? 'Now playing' : 'Play'"
              @click="startPlaylistPlayback(pl)"
            >
              <svg xmlns="http://www.w3.org/2000/svg" class="w-3.5 h-3.5" viewBox="0 0 24 24" fill="currentColor">
                <polygon points="5,3 19,12 5,21"/>
              </svg>
            </button>

            <template v-if="pl.type === 'MODIFIABLE'">
              <button
                class="p-1 rounded text-gray-400 opacity-0 group-hover:opacity-100 hover:text-white hover:bg-gray-700 transition-colors"
                title="Edit"
                @click="openEditPlaylist(pl)"
              >
                <svg xmlns="http://www.w3.org/2000/svg" class="w-3.5 h-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
                  <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
                </svg>
              </button>
              <button
                class="p-1 rounded text-gray-400 opacity-0 group-hover:opacity-100 hover:text-red-400 hover:bg-gray-700 transition-colors"
                title="Delete"
                @click="removePlaylist(pl)"
              >
                <svg xmlns="http://www.w3.org/2000/svg" class="w-3.5 h-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2"/>
                </svg>
              </button>
            </template>
          </div>
        </div>

        <div v-if="playlists.length === 0" class="text-xs text-gray-500 px-3 py-2">
          No playlists yet.
        </div>

        <!-- Directory Sources section -->
        <div class="border-t border-gray-800 mt-2 pt-3">
          <button
            class="flex items-center gap-2 w-full text-sm font-medium text-gray-400 hover:text-gray-200 transition-colors mb-2 px-1"
            @click="showDirSources = !showDirSources"
          >
            <svg xmlns="http://www.w3.org/2000/svg" class="w-3.5 h-3.5 transition-transform shrink-0" :class="showDirSources ? 'rotate-90' : ''" viewBox="0 0 24 24" fill="currentColor">
              <polygon points="5,3 19,12 5,21"/>
            </svg>
            Directory Sources
          </button>

          <div v-if="showDirSources" class="space-y-2">
            <p v-if="dirSourceError" class="p-2 bg-red-900/40 border border-red-700 rounded text-red-300 text-xs">
              {{ dirSourceError }}
            </p>

            <div v-for="ds in directorySources" :key="ds.id" class="p-3 rounded-lg bg-gray-800/60 border border-gray-700">
              <div class="flex items-center justify-between mb-1">
                <div class="text-xs font-medium text-gray-200 truncate flex-1">{{ ds.name }}</div>
                <div class="flex gap-0.5 shrink-0 ml-2">
                  <button
                    class="p-1 rounded text-gray-400 hover:text-green-400 hover:bg-gray-700 transition-colors disabled:opacity-40"
                    :disabled="scanningId === ds.id"
                    title="Scan"
                    @click="scan(ds)"
                  >
                    <svg xmlns="http://www.w3.org/2000/svg" class="w-3.5 h-3.5" :class="scanningId === ds.id ? 'animate-spin' : ''" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <polyline points="23 4 23 10 17 10"/><path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"/>
                    </svg>
                  </button>
                  <button
                    class="p-1 rounded text-gray-400 hover:text-white hover:bg-gray-700 transition-colors"
                    title="Edit"
                    @click="openEditDirSource(ds)"
                  >
                    <svg xmlns="http://www.w3.org/2000/svg" class="w-3.5 h-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
                      <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
                    </svg>
                  </button>
                  <button
                    class="p-1 rounded text-gray-400 hover:text-red-400 hover:bg-gray-700 transition-colors"
                    title="Delete"
                    @click="removeDirSource(ds)"
                  >
                    <svg xmlns="http://www.w3.org/2000/svg" class="w-3.5 h-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2"/>
                    </svg>
                  </button>
                </div>
              </div>
              <div class="text-xs text-gray-500 truncate font-mono">{{ ds.path }}</div>
              <div class="text-xs text-gray-600 mt-0.5">{{ ds.scanMode === 'SINGLE_PLAYLIST' ? 'Single playlist' : 'One per subdirectory' }}</div>
            </div>

            <button
              class="w-full px-3 py-2 text-xs text-gray-400 hover:text-gray-200 border border-dashed border-gray-700 hover:border-gray-500 rounded-lg transition-colors"
              @click="openCreateDirSource"
            >
              + Add directory source
            </button>
          </div>
        </div>
      </div>

      <!-- Right: playlist detail -->
      <div class="flex-1 min-w-0 overflow-y-auto">
        <div v-if="!selectedPlaylist" class="text-gray-500 text-sm mt-4">
          Select a playlist to view its contents.
        </div>

        <div v-else>
          <div class="flex items-start justify-between mb-4 gap-4">
            <div>
              <h3 class="text-lg font-semibold text-gray-100">{{ selectedPlaylist.name }}</h3>
              <p class="text-xs text-gray-500 mt-0.5">
                {{ selectedPlaylist.type === 'DIRECTORY_BASED' ? 'Auto-managed from directory' : 'Modifiable playlist' }}
                · {{ selectedPlaylist.sortField }} {{ selectedPlaylist.sortDirection }}
                <span v-if="selectedPlaylist.sourcePath" class="font-mono ml-1">· {{ selectedPlaylist.sourcePath }}</span>
              </p>
            </div>
            <div class="flex gap-2 shrink-0">
              <button
                class="px-3 py-1.5 bg-green-700 hover:bg-green-600 rounded-lg text-xs font-medium transition-colors flex items-center gap-1.5"
                :class="playingPlaylistId === selectedPlaylist.id ? 'ring-1 ring-green-400' : ''"
                @click="startPlaylistPlayback(selectedPlaylist)"
              >
                <svg xmlns="http://www.w3.org/2000/svg" class="w-3 h-3" viewBox="0 0 24 24" fill="currentColor">
                  <polygon points="5,3 19,12 5,21"/>
                </svg>
                {{ playingPlaylistId === selectedPlaylist.id ? 'Playing' : 'Play' }}
              </button>
              <button
                v-if="selectedPlaylist.type === 'MODIFIABLE'"
                class="px-3 py-1.5 bg-indigo-600 hover:bg-indigo-500 rounded-lg text-xs font-medium transition-colors"
                @click="openAddItem"
              >
                + Add item
              </button>
            </div>
          </div>

          <p v-if="itemError" class="mb-4 p-3 bg-red-900/40 border border-red-700 rounded-lg text-red-300 text-sm">
            {{ itemError }}
          </p>

          <div v-if="itemsLoading" class="text-gray-400 text-sm">Loading…</div>

          <div v-else-if="playlistItems.length === 0" class="text-gray-500 text-sm">
            No items in this playlist.
          </div>

          <!-- Resolved flat list — shown during active playback of this playlist -->
          <div v-else-if="isPlayingSelected && resolvedTracks.length > 0" class="space-y-1">
            <div
              v-for="(track, idx) in resolvedTracks"
              :key="(track.mediaFileId ?? '') + idx"
              class="flex items-center gap-3 px-3 py-2 rounded-lg transition-colors"
              :class="playbackState?.currentPlaylistPosition === idx
                ? 'bg-indigo-900/40 border border-indigo-700/50'
                : 'bg-gray-800/40'"
            >
              <span class="text-xs text-gray-600 w-5 text-right shrink-0 tabular-nums">{{ idx + 1 }}</span>
              <div class="flex-1 min-w-0">
                <div class="text-sm text-gray-200 truncate">{{ track.trackTitle ?? track.fileName }}</div>
                <div class="text-xs text-gray-500 truncate">{{ track.trackArtist ?? '' }}</div>
              </div>
              <span
                v-if="track.sourcePlaylistName"
                class="text-xs px-1.5 py-0.5 rounded shrink-0 bg-purple-900/50 text-purple-300"
              >
                via {{ track.sourcePlaylistName }}
              </span>
            </div>
          </div>

          <!-- Structural editor view — shows top-level files, playlist refs, and their nested files -->
          <div v-else class="space-y-1">
            <template v-for="(row, idx) in editorRows" :key="row.kind + row.outerIdx + idx">

              <!-- PLAYLIST reference row — has move/delete buttons -->
              <div
                v-if="row.kind === 'playlist-ref'"
                class="flex items-center gap-3 px-3 py-2 rounded-lg bg-gray-800/40 hover:bg-gray-800/70 transition-colors group"
              >
                <span class="text-xs text-gray-600 w-5 text-right shrink-0 tabular-nums">{{ idx + 1 }}</span>
                <span class="text-xs px-1.5 py-0.5 rounded shrink-0 font-mono bg-purple-900/50 text-purple-300">LIST</span>
                <div class="flex-1 min-w-0">
                  <div class="text-sm text-gray-200 truncate">{{ row.rawItem.includedPlaylistName ?? row.rawItem.includedPlaylistId }}</div>
                </div>
                <div
                  v-if="selectedPlaylist.type === 'MODIFIABLE'"
                  class="flex items-center gap-0.5 opacity-0 group-hover:opacity-100 transition-opacity shrink-0"
                >
                  <button
                    class="p-1 rounded text-gray-500 hover:text-gray-200 hover:bg-gray-700 transition-colors disabled:opacity-30"
                    :disabled="row.outerIdx === 0"
                    title="Move up"
                    @click="moveItem(row.outerIdx, -1)"
                  >
                    <svg xmlns="http://www.w3.org/2000/svg" class="w-3.5 h-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><polyline points="18 15 12 9 6 15"/></svg>
                  </button>
                  <button
                    class="p-1 rounded text-gray-500 hover:text-gray-200 hover:bg-gray-700 transition-colors disabled:opacity-30"
                    :disabled="row.outerIdx === playlistItems.length - 1"
                    title="Move down"
                    @click="moveItem(row.outerIdx, 1)"
                  >
                    <svg xmlns="http://www.w3.org/2000/svg" class="w-3.5 h-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><polyline points="6 9 12 15 18 9"/></svg>
                  </button>
                  <button
                    class="p-1 rounded text-gray-500 hover:text-red-400 hover:bg-gray-700 transition-colors ml-1"
                    title="Remove"
                    @click="removeItem(playlistItems[row.outerIdx])"
                  >
                    <svg xmlns="http://www.w3.org/2000/svg" class="w-3.5 h-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
                  </button>
                </div>
              </div>

              <!-- Nested file row (from a referenced playlist) — read-only -->
              <div
                v-else-if="row.kind === 'nested-file'"
                class="flex items-center gap-3 px-3 py-1.5 rounded-lg bg-gray-800/20 ml-4"
              >
                <span class="text-xs text-gray-700 w-5 text-right shrink-0 tabular-nums">{{ idx + 1 }}</span>
                <span class="text-xs px-1.5 py-0.5 rounded shrink-0 font-mono bg-blue-900/30 text-blue-400">FILE</span>
                <div class="flex-1 min-w-0">
                  <div class="text-sm text-gray-400 truncate">{{ row.resolved.trackTitle ?? row.resolved.fileName }}</div>
                  <div v-if="row.resolved.trackArtist" class="text-xs text-gray-600 truncate">{{ row.resolved.trackArtist }}</div>
                </div>
                <span class="text-xs px-1.5 py-0.5 rounded shrink-0 bg-purple-900/40 text-purple-400">
                  from {{ row.resolved.sourcePlaylistName }}
                </span>
                <span v-if="row.resolved.durationSeconds != null" class="text-xs text-gray-600 shrink-0 tabular-nums">
                  {{ formatDuration(row.resolved.durationSeconds) }}
                </span>
              </div>

              <!-- Top-level file row — has move/delete buttons -->
              <div
                v-else
                class="flex items-center gap-3 px-3 py-2 rounded-lg bg-gray-800/40 hover:bg-gray-800/70 transition-colors group"
              >
                <span class="text-xs text-gray-600 w-5 text-right shrink-0 tabular-nums">{{ idx + 1 }}</span>
                <span
                  class="text-xs px-1.5 py-0.5 rounded shrink-0 font-mono"
                  :class="row.resolved.itemType === 'MEDIA_FILE' ? 'bg-blue-900/50 text-blue-300' : 'bg-gray-700 text-gray-400'"
                >
                  {{ row.resolved.itemType === 'MEDIA_FILE' ? 'FILE' : 'DIR' }}
                </span>
                <div class="flex-1 min-w-0">
                  <div class="text-sm text-gray-200 truncate">{{ row.resolved.trackTitle ?? row.resolved.fileName }}</div>
                  <div v-if="row.resolved.trackArtist" class="text-xs text-gray-500 truncate">{{ row.resolved.trackArtist }}</div>
                </div>
                <span v-if="row.resolved.durationSeconds != null" class="text-xs text-gray-500 shrink-0 tabular-nums">
                  {{ formatDuration(row.resolved.durationSeconds) }}
                </span>
                <div
                  v-if="selectedPlaylist.type === 'MODIFIABLE'"
                  class="flex items-center gap-0.5 opacity-0 group-hover:opacity-100 transition-opacity shrink-0"
                >
                  <button
                    class="p-1 rounded text-gray-500 hover:text-gray-200 hover:bg-gray-700 transition-colors disabled:opacity-30"
                    :disabled="row.outerIdx === 0"
                    title="Move up"
                    @click="moveItem(row.outerIdx, -1)"
                  >
                    <svg xmlns="http://www.w3.org/2000/svg" class="w-3.5 h-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><polyline points="18 15 12 9 6 15"/></svg>
                  </button>
                  <button
                    class="p-1 rounded text-gray-500 hover:text-gray-200 hover:bg-gray-700 transition-colors disabled:opacity-30"
                    :disabled="row.outerIdx === playlistItems.length - 1"
                    title="Move down"
                    @click="moveItem(row.outerIdx, 1)"
                  >
                    <svg xmlns="http://www.w3.org/2000/svg" class="w-3.5 h-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><polyline points="6 9 12 15 18 9"/></svg>
                  </button>
                  <button
                    class="p-1 rounded text-gray-500 hover:text-red-400 hover:bg-gray-700 transition-colors ml-1"
                    title="Remove"
                    @click="removeItem(playlistItems[row.outerIdx])"
                  >
                    <svg xmlns="http://www.w3.org/2000/svg" class="w-3.5 h-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
                  </button>
                </div>
              </div>

            </template>
          </div>

          <!-- Inline add item form -->
          <div v-if="showAddItem && selectedPlaylist.type === 'MODIFIABLE'" class="mt-4 p-4 rounded-lg border border-gray-700 bg-gray-900">
            <h4 class="text-sm font-medium text-gray-200 mb-3">Add item</h4>

            <p v-if="addItemError" class="mb-3 p-2 bg-red-900/40 border border-red-700 rounded text-red-300 text-xs">
              {{ addItemError }}
            </p>

            <div class="flex gap-4 mb-3">
              <label class="flex items-center gap-1.5 cursor-pointer">
                <input type="radio" v-model="addItemType" value="MEDIA_FILE" class="accent-indigo-500" />
                <span class="text-sm text-gray-300">Media file</span>
              </label>
              <label class="flex items-center gap-1.5 cursor-pointer">
                <input type="radio" v-model="addItemType" value="PLAYLIST" class="accent-indigo-500" />
                <span class="text-sm text-gray-300">Playlist</span>
              </label>
            </div>

            <div v-if="addItemType === 'MEDIA_FILE'" class="mb-3">
              <select
                v-model="addItemMediaFileId"
                class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-200 focus:outline-none focus:border-indigo-500"
              >
                <option v-if="mediaFiles.length === 0" value="" disabled>No media files available</option>
                <option v-for="mf in mediaFiles" :key="mf.id" :value="mf.id">
                  {{ mf.trackTitle ?? mf.originalFileName }}
                </option>
              </select>
            </div>

            <div v-if="addItemType === 'PLAYLIST'" class="mb-3">
              <select
                v-model="addItemPlaylistId"
                class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-200 focus:outline-none focus:border-indigo-500"
              >
                <option value="" disabled>Select a playlist</option>
                <option v-for="pl in addablePlaylistItems" :key="pl.id" :value="pl.id">
                  {{ pl.name }}
                </option>
              </select>
            </div>

            <div class="flex gap-2 justify-end">
              <button
                class="px-3 py-1.5 text-sm text-gray-400 hover:text-gray-200 transition-colors"
                @click="showAddItem = false"
              >
                Cancel
              </button>
              <button
                class="px-3 py-1.5 bg-indigo-600 hover:bg-indigo-500 rounded-lg text-sm font-medium transition-colors disabled:opacity-60"
                :disabled="addingItem || (addItemType === 'MEDIA_FILE' && !addItemMediaFileId) || (addItemType === 'PLAYLIST' && !addItemPlaylistId)"
                @click="submitAddItem"
              >
                {{ addingItem ? 'Adding…' : 'Add' }}
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Create Playlist Modal -->
    <Teleport to="body">
      <div v-if="showCreatePlaylist" class="fixed inset-0 z-50 flex items-center justify-center bg-black/60" @click.self="showCreatePlaylist = false">
        <div class="bg-gray-900 border border-gray-700 rounded-xl p-6 w-full max-w-md shadow-2xl">
          <h3 class="text-lg font-semibold mb-4">New playlist</h3>
          <div class="space-y-4">
            <div>
              <label class="block text-xs text-gray-400 mb-1">Name</label>
              <input
                v-model="createForm.name"
                type="text"
                placeholder="Playlist name"
                class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-100 placeholder-gray-600 focus:outline-none focus:border-indigo-500"
                @keydown.enter="submitCreatePlaylist"
              />
            </div>
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs text-gray-400 mb-1">Sort by</label>
                <select v-model="createForm.sortField" class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-200 focus:outline-none focus:border-indigo-500">
                  <option v-for="f in sortFieldOptions" :key="f" :value="f">{{ f }}</option>
                </select>
              </div>
              <div>
                <label class="block text-xs text-gray-400 mb-1">Direction</label>
                <select v-model="createForm.sortDirection" class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-200 focus:outline-none focus:border-indigo-500">
                  <option value="ASC">Ascending</option>
                  <option value="DESC">Descending</option>
                </select>
              </div>
            </div>
          </div>
          <div class="flex justify-end gap-3 mt-6">
            <button class="px-4 py-2 rounded-lg text-sm text-gray-400 hover:text-gray-200 transition-colors" :disabled="creating" @click="showCreatePlaylist = false">
              Cancel
            </button>
            <button
              class="px-4 py-2 rounded-lg text-sm font-medium bg-indigo-600 hover:bg-indigo-500 transition-colors disabled:opacity-60"
              :disabled="creating || !createForm.name.trim()"
              @click="submitCreatePlaylist"
            >
              {{ creating ? 'Creating…' : 'Create' }}
            </button>
          </div>
        </div>
      </div>
    </Teleport>

    <!-- Edit Playlist Modal -->
    <Teleport to="body">
      <div v-if="editingPlaylist" class="fixed inset-0 z-50 flex items-center justify-center bg-black/60" @click.self="editingPlaylist = null">
        <div class="bg-gray-900 border border-gray-700 rounded-xl p-6 w-full max-w-md shadow-2xl">
          <h3 class="text-lg font-semibold mb-4">Edit playlist</h3>
          <div class="space-y-4">
            <div>
              <label class="block text-xs text-gray-400 mb-1">Name</label>
              <input
                v-model="editPlaylistForm.name"
                type="text"
                class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-100 focus:outline-none focus:border-indigo-500"
                @keydown.enter="submitEditPlaylist"
              />
            </div>
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs text-gray-400 mb-1">Sort by</label>
                <select v-model="editPlaylistForm.sortField" class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-200 focus:outline-none focus:border-indigo-500">
                  <option v-for="f in sortFieldOptions" :key="f" :value="f">{{ f }}</option>
                </select>
              </div>
              <div>
                <label class="block text-xs text-gray-400 mb-1">Direction</label>
                <select v-model="editPlaylistForm.sortDirection" class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-200 focus:outline-none focus:border-indigo-500">
                  <option value="ASC">Ascending</option>
                  <option value="DESC">Descending</option>
                </select>
              </div>
            </div>
          </div>
          <div class="flex justify-end gap-3 mt-6">
            <button class="px-4 py-2 rounded-lg text-sm text-gray-400 hover:text-gray-200 transition-colors" :disabled="savingPlaylist" @click="editingPlaylist = null">
              Cancel
            </button>
            <button
              class="px-4 py-2 rounded-lg text-sm font-medium bg-indigo-600 hover:bg-indigo-500 transition-colors disabled:opacity-60"
              :disabled="savingPlaylist || !editPlaylistForm.name.trim()"
              @click="submitEditPlaylist"
            >
              {{ savingPlaylist ? 'Saving…' : 'Save' }}
            </button>
          </div>
        </div>
      </div>
    </Teleport>

    <!-- Create Directory Source Modal -->
    <Teleport to="body">
      <div v-if="showCreateDirSource" class="fixed inset-0 z-50 flex items-center justify-center bg-black/60" @click.self="showCreateDirSource = false">
        <div class="bg-gray-900 border border-gray-700 rounded-xl p-6 w-full max-w-md shadow-2xl">
          <h3 class="text-lg font-semibold mb-4">Add directory source</h3>
          <p v-if="dirSourceError" class="mb-3 p-3 bg-red-900/40 border border-red-700 rounded-lg text-red-300 text-sm">{{ dirSourceError }}</p>
          <div class="space-y-4">
            <div>
              <label class="block text-xs text-gray-400 mb-1">Name</label>
              <input
                v-model="createDirSourceForm.name"
                type="text"
                placeholder="e.g. My Music"
                class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-100 placeholder-gray-600 focus:outline-none focus:border-indigo-500"
              />
            </div>
            <div>
              <label class="block text-xs text-gray-400 mb-1">Path</label>
              <input
                v-model="createDirSourceForm.path"
                type="text"
                placeholder="/path/to/music"
                class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-100 font-mono placeholder-gray-600 focus:outline-none focus:border-indigo-500"
              />
            </div>
            <div>
              <label class="block text-xs text-gray-400 mb-1">Scan mode</label>
              <select v-model="createDirSourceForm.scanMode" class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-200 focus:outline-none focus:border-indigo-500">
                <option value="SINGLE_PLAYLIST">Single playlist (all files recursively)</option>
                <option value="MULTI_PLAYLIST">Multi playlist (one per subdirectory)</option>
              </select>
            </div>
          </div>
          <div class="flex justify-end gap-3 mt-6">
            <button class="px-4 py-2 rounded-lg text-sm text-gray-400 hover:text-gray-200 transition-colors" :disabled="creatingDirSource" @click="showCreateDirSource = false">
              Cancel
            </button>
            <button
              class="px-4 py-2 rounded-lg text-sm font-medium bg-indigo-600 hover:bg-indigo-500 transition-colors disabled:opacity-60"
              :disabled="creatingDirSource || !createDirSourceForm.name.trim() || !createDirSourceForm.path.trim()"
              @click="submitCreateDirSource"
            >
              {{ creatingDirSource ? 'Adding…' : 'Add' }}
            </button>
          </div>
        </div>
      </div>
    </Teleport>

    <!-- Edit Directory Source Modal -->
    <Teleport to="body">
      <div v-if="editingDirSource" class="fixed inset-0 z-50 flex items-center justify-center bg-black/60" @click.self="editingDirSource = null">
        <div class="bg-gray-900 border border-gray-700 rounded-xl p-6 w-full max-w-md shadow-2xl">
          <h3 class="text-lg font-semibold mb-4">Edit directory source</h3>
          <p v-if="dirSourceError" class="mb-3 p-3 bg-red-900/40 border border-red-700 rounded-lg text-red-300 text-sm">{{ dirSourceError }}</p>
          <div class="space-y-4">
            <div>
              <label class="block text-xs text-gray-400 mb-1">Name</label>
              <input
                v-model="editDirSourceForm.name"
                type="text"
                class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-100 focus:outline-none focus:border-indigo-500"
              />
            </div>
            <div>
              <label class="block text-xs text-gray-400 mb-1">Path</label>
              <input
                v-model="editDirSourceForm.path"
                type="text"
                class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-100 font-mono focus:outline-none focus:border-indigo-500"
              />
            </div>
            <div>
              <label class="block text-xs text-gray-400 mb-1">Scan mode</label>
              <select v-model="editDirSourceForm.scanMode" class="w-full px-3 py-2 rounded-lg bg-gray-800 border border-gray-700 text-sm text-gray-200 focus:outline-none focus:border-indigo-500">
                <option value="SINGLE_PLAYLIST">Single playlist (all files recursively)</option>
                <option value="MULTI_PLAYLIST">Multi playlist (one per subdirectory)</option>
              </select>
            </div>
          </div>
          <div class="flex justify-end gap-3 mt-6">
            <button class="px-4 py-2 rounded-lg text-sm text-gray-400 hover:text-gray-200 transition-colors" :disabled="savingDirSource" @click="editingDirSource = null">
              Cancel
            </button>
            <button
              class="px-4 py-2 rounded-lg text-sm font-medium bg-indigo-600 hover:bg-indigo-500 transition-colors disabled:opacity-60"
              :disabled="savingDirSource || !editDirSourceForm.name.trim() || !editDirSourceForm.path.trim()"
              @click="submitEditDirSource"
            >
              {{ savingDirSource ? 'Saving…' : 'Save' }}
            </button>
          </div>
        </div>
      </div>
    </Teleport>
  </div>
</template>
