# Changelog

## v43 — 2026-11-23

- Categories screen with seven type cards; five-tab bottom navigation (Home, Browse, Categories, Recent, Settings).
- View & Sort bottom sheet: list, grid, waterfall and compact views, four sort keys with direction, hidden-file toggle.
- ZIP archive viewer: browse inside an archive, extract a single entry or everything.
- Per-type folder icons, `% USED` pill in the browser header, size beside the count on the home tiles.
- Deep-navy palette, suite adaptive icon from `nijatva-design`, single-file Rename in the selection bar.
- Fixed: storage bar never rendered segments; bottom nav ignored the light theme; unbounded thumbnail cache; 40-page PDF memory; junk size counted undeletable `Android/data`.
- Permissions reduced to the file-manager minimum: dropped `READ_MEDIA_*` and `QUERY_ALL_PACKAGES`, added targeted `<queries>` instead.

## v34 — 2026-11-17

- Search, category and recent loading moved off the UI thread.
- Image conversion downsamples; archive-safe back navigation; Open-with support via VIEW filters.

## v21 — 2026-11-14

- First Nijatva File Manager build: browser, media player, text editor, PDF viewer, ZIP, Smart Clean, App Manager, Recycle Bin.
