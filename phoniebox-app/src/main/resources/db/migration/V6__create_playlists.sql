-- Directory source configurations
CREATE TABLE IF NOT EXISTS directory_sources (
    id        TEXT NOT NULL PRIMARY KEY,
    name      TEXT NOT NULL,
    path      TEXT NOT NULL,
    scan_mode TEXT NOT NULL DEFAULT 'SINGLE_PLAYLIST'
);

-- Both modifiable and directory-based playlists
CREATE TABLE IF NOT EXISTS playlists (
    id             TEXT NOT NULL PRIMARY KEY,
    name           TEXT NOT NULL,
    type           TEXT NOT NULL DEFAULT 'MODIFIABLE',
    sort_field     TEXT NOT NULL DEFAULT 'DEFAULT',
    sort_direction TEXT NOT NULL DEFAULT 'ASC',
    source_id      TEXT NULL REFERENCES directory_sources(id) ON DELETE CASCADE,
    source_path    TEXT NULL
);

-- Items in modifiable playlists (directory-based playlists have no stored items)
CREATE TABLE IF NOT EXISTS playlist_items (
    id                   TEXT    NOT NULL PRIMARY KEY,
    playlist_id          TEXT    NOT NULL REFERENCES playlists(id) ON DELETE CASCADE,
    position             INTEGER NOT NULL DEFAULT 0,
    item_type            TEXT    NOT NULL DEFAULT 'MEDIA_FILE',
    media_file_id        TEXT    NULL,
    included_playlist_id TEXT    NULL REFERENCES playlists(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_playlist_items_playlist_id ON playlist_items(playlist_id);
CREATE INDEX IF NOT EXISTS idx_playlists_source_id ON playlists(source_id);
