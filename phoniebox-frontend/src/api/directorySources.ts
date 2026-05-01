export interface DirectorySource {
  id: string
  name: string
  path: string
  scanMode: 'SINGLE_PLAYLIST' | 'MULTI_PLAYLIST'
}

export interface ConfigureDirectorySourcePayload {
  name: string
  path: string
  scanMode: 'SINGLE_PLAYLIST' | 'MULTI_PLAYLIST'
}

export async function listDirectorySources(): Promise<DirectorySource[]> {
  const res = await fetch('/api/directory-sources')
  if (!res.ok) throw new Error(`Failed to list directory sources: ${res.status}`)
  return res.json()
}

export async function configureDirectorySource(
  payload: ConfigureDirectorySourcePayload,
): Promise<DirectorySource> {
  const res = await fetch('/api/directory-sources', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!res.ok) throw new Error(`Failed to configure directory source: ${res.status}`)
  return res.json()
}

export async function updateDirectorySource(
  id: string,
  payload: ConfigureDirectorySourcePayload,
): Promise<DirectorySource> {
  const res = await fetch(`/api/directory-sources/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!res.ok) throw new Error(`Failed to update directory source: ${res.status}`)
  return res.json()
}

export async function deleteDirectorySource(id: string): Promise<void> {
  const res = await fetch(`/api/directory-sources/${id}`, { method: 'DELETE' })
  if (!res.ok) throw new Error(`Failed to delete directory source: ${res.status}`)
}

export async function scanDirectorySource(id: string): Promise<void> {
  const res = await fetch(`/api/directory-sources/${id}/scan`, { method: 'POST' })
  if (!res.ok) throw new Error(`Failed to scan directory source: ${res.status}`)
}
