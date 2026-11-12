package dev.nandi0813.practice.manager.gui.guis;

/** Slot math for the Fighters menu. Team layout: header row, team rows, bottom border; team 1 in columns 0-3, divider in 4, team 2 in 5-8. */
final class SpectatorTargetsLayout {

    static final int PER_TEAM_ROW = 4;
    static final int PER_FFA_ROW = 7;
    static final int MAX_BODY_ROWS = 4;
    static final int DIVIDER_COLUMN = 4;
    static final int TEAM1_HEADER_SLOT = 1;
    static final int TEAM2_HEADER_SLOT = 7;

    private SpectatorTargetsLayout() {}

    // body rows needed for `count` items at `perRow`, clamped 1..MAX_BODY_ROWS; total rows = body + 2
    static int bodyRows(int count, int perRow) {
        return Math.clamp((count + perRow - 1) / perRow, 1, MAX_BODY_ROWS);
    }

    // side 0 = left (team 1), 1 = right (team 2); index 0-based
    static int teamSlot(int side, int index) {
        int row = 1 + index / PER_TEAM_ROW;
        int col = (side == 0 ? 0 : DIVIDER_COLUMN + 1) + index % PER_TEAM_ROW;
        return row * 9 + col;
    }

    static int ffaSlot(int index) {
        return (1 + index / PER_FFA_ROW) * 9 + 1 + index % PER_FFA_ROW;
    }
}
