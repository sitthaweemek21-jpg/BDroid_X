# -*- coding: utf-8 -*-
"""Multithreaded ASTC compression must give the same bytes as single-threaded.

Needs a host build of libastcenc.so on the loader path (LD_LIBRARY_PATH);
skipped when it cannot be loaded (e.g. CI without the library).
"""
import os
import random
import sys
import types
import unittest
from pathlib import Path

PYTHON_DIR = Path(__file__).resolve().parents[2] / 'main' / 'python'
if str(PYTHON_DIR) not in sys.path:
    sys.path.insert(0, str(PYTHON_DIR))

# repacker imports UnityPy at module level; the ASTC path does not use it.
if 'UnityPy' not in sys.modules:
    fake = types.ModuleType('UnityPy')
    fake.config = types.SimpleNamespace(FALLBACK_UNITY_VERSION=None)
    helpers = types.ModuleType('UnityPy.helpers')
    helpers.TypeTreeHelper = types.SimpleNamespace(read_typetree_boost=True)
    fake.helpers = helpers
    sys.modules['UnityPy'] = fake
    sys.modules['UnityPy.helpers'] = helpers

try:
    from repacker import repacker
    _LIB = repacker._load_astcenc_library()
except Exception:  # missing PIL or library
    repacker = None
    _LIB = None


@unittest.skipIf(_LIB is None, 'libastcenc.so not loadable on this host')
class AstcThreadsTest(unittest.TestCase):

    def _image(self, w, h):
        rnd = random.Random(1234)
        return bytes(rnd.getrandbits(8) for _ in range(w * h * 4))

    def test_multithreaded_matches_single_threaded(self):
        w, h = 64, 48
        img = self._image(w, h)
        single, err1 = repacker.compress_image_astc(img, w, h, 4, 4, threads=1)
        multi, err2 = repacker.compress_image_astc(img, w, h, 4, 4, threads=4)
        self.assertIsNone(err1)
        self.assertIsNone(err2)
        self.assertEqual(len(single), (w // 4) * (h // 4) * 16)
        self.assertEqual(single, multi)

    def test_default_thread_count_is_split_across_parallel_textures(self):
        expected = max(1, (os.cpu_count() or 1) // repacker.MAX_PARALLEL_TEXTURES)
        self.assertEqual(repacker._astc_thread_count(), expected)


if __name__ == '__main__':
    unittest.main()
