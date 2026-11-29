#!/usr/bin/env python3
"""Focused scanner for MATCH_BALL sample-context state and result flags."""
from __future__ import annotations

from scan_native_match_player_fields import FIELD_LABELS, main

# Restrict scanning to the sample-context fields used by MATCH_BALL's
# time/trajectory postprocessor and the immediately adjacent state inputs.
# Field offsets are not assumed to be MATCH_PLAYER-root offsets: callsite
# object identity must be recovered in the Ghidra output.
FIELD_LABELS.clear()
FIELD_LABELS.update({
    0x02F4: "MATCH_BALL_SAMPLE_CONTEXT_STATE_BYTE_2F4",
    0x02F6: "MATCH_BALL_SAMPLE_CONTEXT_POSTPROCESS_FLAG_2F6",
    0x02F7: "MATCH_BALL_SAMPLE_CONTEXT_TERMINAL_FLAG_2F7",
    0x02F9: "MATCH_BALL_SAMPLE_CONTEXT_TICK_GATE_2F9",
    0x029C: "MATCH_BALL_SAMPLE_CONTEXT_TIME_INDEX_29C",
    0x02A0: "MATCH_BALL_SAMPLE_CONTEXT_DIRECTION_OR_STATE_2A0",
})

if __name__ == "__main__":
    main()
