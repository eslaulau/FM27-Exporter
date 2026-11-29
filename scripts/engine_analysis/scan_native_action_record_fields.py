#!/usr/bin/env python3
"""Focused scanner for MATCH_PLAYER +0x1D50 action-record consumers."""
from __future__ import annotations
from scan_native_match_player_fields import FIELD_LABELS, main

# Reuse the validated PE/RUNTIME_FUNCTION + Capstone scanner, restricted to
# the action-record root field. The label intentionally contains the existing
# Ghidra priority token PLAYER_ACTION_RECORD_APPLIER, so only these functions
# are promoted in the dedicated decompilation pass.
FIELD_LABELS.clear()
FIELD_LABELS[0x1D50] = "MATCH_PLAYER_ACTION_RECORD_APPLIER_BUFFER"

if __name__ == "__main__":
    main()
