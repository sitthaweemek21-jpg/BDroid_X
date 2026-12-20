# -*- coding: utf-8 -*-
"""Builds characters.json (display metadata) and bundle_hints.json.

Display names/costumes come from the community metadata page; bundle targets
come from the catalog index (and, for families the catalog cannot bridge, from
the page's own bundle column as a last-resort hint).
"""
import json
import os
import re
import time
from pathlib import Path
from urllib.parse import urljoin

import requests
from bs4 import BeautifulSoup

METADATA_URL = 'https://browndust2modding.pages.dev/characters'

_HASH_RE = re.compile(r'^[0-9a-f]{32}$', re.IGNORECASE)
_CHAR_ID_RE = re.compile(r'^char(\d{6})$', re.IGNORECASE)
_FAMILY_RE = re.compile(
    r'^(char\d{6}|npc\w+|illust_dating\w+|illust_talk\w+|illust_special\w+|specialillust\w+)$',
    re.IGNORECASE,
)


def _fetch_character_metadata_map():
    """Return (metadata_map, hint_map) scraped from the community page."""
    print('[Python] Fetching character list from website...')
    try:
        response = requests.get(METADATA_URL, timeout=20)
        response.raise_for_status()
    except requests.exceptions.RequestException as e:
        return False, 'Failed to retrieve webpage: {}'.format(e), None, None

    soup = BeautifulSoup(response.text, 'html.parser')
    table_body = soup.find('tbody')
    if not table_body:
        return False, 'Could not find data table in HTML', None, None

    metadata_map = {}
    hint_map = {}
    last_character = ''

    for row in table_body.find_all('tr'):
        cells = [c.get_text(strip=True) for c in row.find_all('td')]
        hashes = [c.lower() for c in cells if _HASH_RE.match(c)]
        if len(cells) == 5:
            character = cells[0]
            last_character = character
            file_id = cells[1].lower()
            costume = cells[2]
        elif len(cells) == 4:
            character = last_character
            file_id = cells[0].lower()
            costume = cells[1]
        else:
            continue
        if not file_id or not costume:
            continue
        metadata_map[file_id] = {'character': character or 'Unknown Character', 'costume': costume}
        if hashes:
            hint_map[file_id] = hashes[-1]

    print('[Python] Metadata for {} file ids ({} bundle hints).'.format(
        len(metadata_map), len(hint_map)))
    return True, 'OK', metadata_map, hint_map


def _best_family_bundle(index, stem, censored):
    """Pick the strongest non-censored bundle for a family stem."""
    scores = (index.get('family') or {}).get((stem or '').lower())
    if not scores:
        return None
    blocked = set(censored.get((stem or '').lower(), ()))
    candidates = [(bundle, score) for bundle, score in scores.items() if bundle not in blocked]
    if not candidates:
        return None
    candidates.sort(key=lambda item: (-item[1], item[0]))
    return candidates[0][0]


def build_character_data(index, metadata_map, hint_map):
    """Assemble characters.json entries + resolver hints from the index."""
    index = index or {}
    bundles = index.get('bundles') or {}
    censored = index.get('censored') or {}

    file_ids = set(metadata_map) | set(index.get('family') or {})
    entries = []
    hints = {}

    for file_id in sorted(file_ids):
        lowered = file_id.lower()
        if not _FAMILY_RE.match(lowered):
            continue
        metadata = metadata_map.get(lowered) or {}
        if not metadata:
            continue

        base = {
            'character': metadata.get('character', 'Unknown Character'),
            'file_id': lowered,
            'costume': metadata.get('costume', 'Unknown ({})'.format(lowered)),
        }

        idle_bundle = _best_family_bundle(index, lowered, censored)
        if idle_bundle:
            idle_entry = dict(base)
            idle_entry['type'] = 'idle'
            idle_entry['hashed_name'] = idle_bundle
            entries.append(idle_entry)

        char_match = _CHAR_ID_RE.match(lowered)
        if char_match:
            cutscene_bundle = _best_family_bundle(
                index, 'cutscene_char{}'.format(char_match.group(1)), censored)
            if cutscene_bundle:
                cutscene_entry = dict(base)
                cutscene_entry['type'] = 'cutscene'
                cutscene_entry['hashed_name'] = cutscene_bundle
                entries.append(cutscene_entry)

        hint = hint_map.get(lowered)
        if hint and hint in bundles:
            hints[lowered] = hint
            if not idle_bundle:
                hint_entry = dict(base)
                hint_entry['type'] = 'idle'
                hint_entry['hashed_name'] = hint
                entries.append(hint_entry)

    return entries, hints


def scrape_and_save_from_index(output_dir, version, index, quality='HD'):
    """Write characters.json and bundle_hints.json. Returns (success, message)."""
    if not version:
        return False, 'Version not provided to scraper.'
    if not index:
        return False, 'Catalog index is missing.'

    success, message, metadata_map, hint_map = _fetch_character_metadata_map()
    if not success:
        return False, message

    entries, hints = build_character_data(index, metadata_map, hint_map)
    if not entries:
        return False, 'No character data could be generated from the catalog.'

    output_path = Path(output_dir)
    output_path.mkdir(parents=True, exist_ok=True)
    with open(output_path / 'characters.json', 'w', encoding='utf-8') as handle:
        json.dump({'version': version, 'quality': quality, 'characters': entries}, handle,
                  indent=4, ensure_ascii=False)

    with open(output_path / 'bundle_hints.json', 'w', encoding='utf-8') as handle:
        json.dump(hints, handle, ensure_ascii=False, separators=(',', ':'))

    print('[Python] Saved {} character entries and {} hints.'.format(len(entries), len(hints)))
    return True, 'Scraper completed successfully.'


def load_bundle_hints(output_dir):
    try:
        with open(Path(output_dir) / 'bundle_hints.json', 'r', encoding='utf-8') as handle:
            data = json.load(handle)
        return data if isinstance(data, dict) else {}
    except (OSError, ValueError):
        return {}


# ---------------------------------------------------------------------------
# Live catalog / portraits (so new characters appear without an app update)
# ---------------------------------------------------------------------------
LIVE_CATALOG_FILENAME = 'catalog_live.json'
LIVE_PORTRAITS_FILENAME = 'portraits_live.json'
LIVE_REFRESH_TTL_SEC = 3 * 3600
LIVE_MIN_ENTRIES = 50

_ANY_ID_RE = re.compile(
    r'^(char\d{6}|npc\w+|illust_\w+|storypack\w+|specialillust\w+)$', re.IGNORECASE)
_CATALOG_CHAR_RE = re.compile(r'^char(\d{6})$', re.IGNORECASE)
_CATALOG_DATING_RE = re.compile(r'^illust_dating\d+(?:_(\d+))?$', re.IGNORECASE)
_DATING_SUFFIX_RE = re.compile(r'\s*/\s*DATING(?:\s+SIM)?\s*$', re.IGNORECASE)
_NUM_RE = re.compile(r'_(\d+)\.(?:png|webp|jpg|jpeg)$', re.IGNORECASE)


def _read_json(path):
    try:
        with open(path, 'r', encoding='utf-8') as handle:
            return json.load(handle)
    except (OSError, ValueError, TypeError):
        return None


def _write_json_atomic(path, payload):
    tmp = str(path) + '.tmp'
    with open(tmp, 'w', encoding='utf-8') as handle:
        json.dump(payload, handle, indent=1, ensure_ascii=False)
    os.replace(tmp, str(path))


def _known_nums(*payloads):
    """id -> num from catalog payloads (later payloads win)."""
    nums = {}
    for payload in payloads:
        if not isinstance(payload, dict):
            continue
        for ch in payload.get('characters') or []:
            for e in ch.get('entries') or []:
                try:
                    nums[e['id']] = int(e.get('num') or 0)
                except (KeyError, TypeError, ValueError):
                    continue
    return nums


def _parse_catalog_rows(html):
    """Parse the community page into [(character, id, costume, url, idle, cutscene)]."""
    soup = BeautifulSoup(html, 'html.parser')
    body = soup.find('tbody')
    if not body:
        return None
    rows = []
    last_character = ''
    for tr in body.find_all('tr'):
        tds = tr.find_all(['td', 'th'])
        texts = [c.get_text(strip=True) for c in tds]
        k = next((i for i, t in enumerate(texts) if _ANY_ID_RE.match(t)), None)
        if k is None:
            continue
        if k >= 1 and texts[k - 1]:
            last_character = texts[k - 1]
        file_id = texts[k].lower()
        costume = texts[k + 1] if k + 1 < len(texts) else ''
        idle = texts[k + 2].lower() if k + 2 < len(texts) and _HASH_RE.match(texts[k + 2]) else ''
        cut = texts[k + 3].lower() if k + 3 < len(texts) and _HASH_RE.match(texts[k + 3]) else ''
        img = tds[k + 1].find('img') if k + 1 < len(tds) else None
        src = (img.get('src') or '').strip() if img else ''
        url = urljoin(METADATA_URL, src) if src else ''
        rows.append((last_character or 'Unknown Character', file_id, costume, url, idle, cut))
    return rows


def build_live_catalog(rows, nums):
    """Return (catalog_payload, portraits_dict). Only char ids and dating illustrations."""
    groups = {}
    portraits = {}
    next_num = max(nums.values()) if nums else 0
    for character, file_id, costume, url, idle, cut in rows:
        char_m = _CATALOG_CHAR_RE.match(file_id)
        dating_m = _CATALOG_DATING_RE.match(file_id)
        if not (char_m or dating_m) or not costume:
            continue
        if char_m:
            entry_id = char_m.group(1)
            title = costume
        else:
            entry_id = file_id
            base = _DATING_SUFFIX_RE.sub('', costume)
            part = dating_m.group(1)
            title = '{} / DATING{}'.format(base, ' ' + part if part else '')
        flags = (1 if idle else 0) | (2 if cut else 0)
        num_m = _NUM_RE.search(url)
        if char_m and num_m:
            num = int(num_m.group(1))
        elif entry_id in nums:
            num = nums[entry_id]
        elif char_m:
            next_num += 1
            num = next_num
        else:
            num = 0
        entry = {'id': entry_id, 'costume': title, 'flags': flags, 'num': num, 'url': url}
        groups.setdefault(character, []).append(entry)
        if char_m and url.startswith('https://') and file_id not in portraits:
            portraits[file_id] = url
    characters = [{'name': name, 'entries': entries} for name, entries in groups.items()]
    return {'version': 1, 'source': METADATA_URL, 'characters': characters}, dict(sorted(portraits.items()))


def update_catalog_data(output_dir, seed_json=None, force=False):
    """Refresh catalog_live.json / portraits_live.json from the community page.

    seed_json: text of the bundled catalog.json (used to keep release-order numbers).
    Returns [status, message] with status SUCCESS, SKIPPED or FAILED. The bundled
    assets stay as the fallback, so a failure here never breaks the catalog.
    """
    try:
        out = Path(output_dir)
        out.mkdir(parents=True, exist_ok=True)
        catalog_path = out / LIVE_CATALOG_FILENAME
        portraits_path = out / LIVE_PORTRAITS_FILENAME
        if not force and catalog_path.exists() and portraits_path.exists():
            try:
                age = time.time() - catalog_path.stat().st_mtime
                if 0 <= age < LIVE_REFRESH_TTL_SEC:
                    return ['SKIPPED', 'Live catalog is fresh.']
            except OSError:
                pass

        try:
            response = requests.get(METADATA_URL, timeout=20)
            response.raise_for_status()
        except requests.exceptions.RequestException as e:
            return ['FAILED', 'Failed to retrieve webpage: {}'.format(e)]

        rows = _parse_catalog_rows(response.text)
        if not rows:
            return ['FAILED', 'Could not find data table in HTML']

        seed = None
        if seed_json:
            try:
                seed = json.loads(seed_json)
            except ValueError:
                seed = None
        previous = _read_json(catalog_path)
        nums = _known_nums(seed, previous)

        catalog, portraits = build_live_catalog(rows, nums)
        count = sum(len(c['entries']) for c in catalog['characters'])
        baseline = sum(len(c['entries']) for c in (previous or seed or {}).get('characters', []))
        if count < max(LIVE_MIN_ENTRIES, int(baseline * 0.7)):
            return ['FAILED', 'Parsed only {} entries (expected about {}); page layout may have changed.'.format(
                count, baseline)]

        if previous == catalog and _read_json(portraits_path) == {'version': 1, 'source': METADATA_URL, 'portraits': portraits}:
            os.utime(str(catalog_path), None)
            return ['SKIPPED', 'Live catalog is unchanged.']

        _write_json_atomic(portraits_path, {'version': 1, 'source': METADATA_URL, 'portraits': portraits})
        _write_json_atomic(catalog_path, catalog)
        return ['SUCCESS', 'Live catalog saved: {} entries, {} portraits.'.format(count, len(portraits))]
    except Exception:
        import traceback
        return ['FAILED', traceback.format_exc()]
