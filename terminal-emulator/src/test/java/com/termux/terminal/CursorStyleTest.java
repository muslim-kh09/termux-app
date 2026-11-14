package com.termux.terminal;

import java.util.ArrayList;
import java.util.List;

/** Cursor style and blink behaviour of the terminal emulator. */
public class CursorStyleTest extends TerminalTestCase {

    static final class RecordingClient implements TerminalSessionClient {
        Integer cursorStyle;
        final List<Boolean> cursorStateChanges = new ArrayList<>();

        @Override
        public void onTextChanged(TerminalSession changedSession) {
        }

        @Override
        public void onTitleChanged(TerminalSession changedSession) {
        }

        @Override
        public void onSessionFinished(TerminalSession finishedSession) {
        }

        @Override
        public void onCopyTextToClipboard(TerminalSession session, String text) {
        }

        @Override
        public void onPasteTextFromClipboard(TerminalSession session) {
        }

        @Override
        public void onBell(TerminalSession session) {
        }

        @Override
        public void onColorsChanged(TerminalSession session) {
        }

        @Override
        public void onTerminalCursorStateChange(boolean state) {
            cursorStateChanges.add(state);
        }

        @Override
        public void setTerminalShellPid(TerminalSession session, int pid) {
        }

        @Override
        public Integer getTerminalCursorStyle() {
            return cursorStyle;
        }

        @Override
        public void logError(String tag, String message) {
        }

        @Override
        public void logWarn(String tag, String message) {
        }

        @Override
        public void logInfo(String tag, String message) {
        }

        @Override
        public void logDebug(String tag, String message) {
        }

        @Override
        public void logVerbose(String tag, String message) {
        }

        @Override
        public void logStackTraceWithMessage(String tag, String message, Exception e) {
        }

        @Override
        public void logStackTrace(String tag, Exception e) {
        }

        @Override
        public boolean hasLogLevelDebug() {
            return false;
        }

        @Override
        public boolean hasLogLevelVerbose() {
            return false;
        }
    }

    private RecordingClient mClient;

    private void withClientTerminalSized(int columns, int rows) {
        mClient = new RecordingClient();
        mTerminal = new TerminalEmulator(mOutput, columns, rows, INITIAL_CELL_WIDTH_PIXELS, INITIAL_CELL_HEIGHT_PIXELS, rows * 2, mClient);
    }

    /** DECSCUSR odd values blink, even values are steady and value 0 returns to the user default. */
    public void testDecscusrBlinkAndDefaultStyle() {
        mClient = new RecordingClient();
        mClient.cursorStyle = TerminalEmulator.TERMINAL_CURSOR_STYLE_UNDERLINE;
        mTerminal = new TerminalEmulator(mOutput, 3, 3, INITIAL_CELL_WIDTH_PIXELS, INITIAL_CELL_HEIGHT_PIXELS, 6, mClient);
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_UNDERLINE, mTerminal.getCursorStyle());
        assertFalse(mTerminal.isCursorBlinking());

        enterString("\033[1 q");
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_BLOCK, mTerminal.getCursorStyle());
        assertTrue(mTerminal.isCursorBlinking());
        enterString("\033[2 q");
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_BLOCK, mTerminal.getCursorStyle());
        assertFalse(mTerminal.isCursorBlinking());
        enterString("\033[3 q");
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_UNDERLINE, mTerminal.getCursorStyle());
        assertTrue(mTerminal.isCursorBlinking());
        enterString("\033[4 q");
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_UNDERLINE, mTerminal.getCursorStyle());
        assertFalse(mTerminal.isCursorBlinking());
        enterString("\033[5 q");
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_BAR, mTerminal.getCursorStyle());
        assertTrue(mTerminal.isCursorBlinking());
        enterString("\033[6 q");
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_BAR, mTerminal.getCursorStyle());
        assertFalse(mTerminal.isCursorBlinking());

        // Zero goes back to the default style of the client and the user's blink setting.
        enterString("\033[0 q");
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_UNDERLINE, mTerminal.getCursorStyle());
        assertFalse(mTerminal.isCursorBlinking());

        mTerminal.setCursorBlinkingEnabled(true);
        enterString("\033[2 q");
        assertFalse("An application steady cursor wins over the user blink setting", mTerminal.isCursorBlinking());
        enterString("\033[0 q");
        assertTrue("The user blink setting applies again after DECSCUSR 0", mTerminal.isCursorBlinking());

        mTerminal.setCursorBlinkingEnabled(false);
        enterString("\033[1 q");
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_BLOCK, mTerminal.getCursorStyle());
        enterString("\033[3 q");
        assertTrue("An application blinking cursor wins over the user blink setting", mTerminal.isCursorBlinking());
        mTerminal.reset();
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_UNDERLINE, mTerminal.getCursorStyle());
        assertFalse(mTerminal.isCursorBlinking());
    }

    /** DECRC has to restore a pending wrap, so writing continues on the next row instead of overwriting the cell. */
    public void testDecscRestoresPendingWrap() {
        withTerminalSized(3, 3).enterString("abc\0337\033[2;1Hxy\0338d");
        assertLinesAre("abc", "dy ", "   ");

        // A cursor saved before the last column must not get a pending wrap.
        withTerminalSized(3, 3).enterString("a\0337\033[3;1H\0338bc");
        assertLinesAre("abc", "   ", "   ");
    }

    /** DECSC and DECRC include the SGR 58 underline color. */
    public void testDecscRestoresUnderlineColor() {
        withTerminalSized(3, 3).enterString("\033[58;5;123m\0337\033[59m");
        assertEquals(TextStyle.COLOR_INDEX_FOREGROUND, mTerminal.mUnderlineColor);
        enterString("\0338");
        assertEquals(123, mTerminal.mUnderlineColor);

        enterString("\033[58;2;1;2;3m\0337\033[0m\0338");
        assertEquals(0xff010203, mTerminal.mUnderlineColor);

        mTerminal.reset();
        assertEquals(TextStyle.COLOR_INDEX_FOREGROUND, mTerminal.mUnderlineColor);
    }

    /** DECSET 7, 8 and 9 must not look like cursor visibility changes, and DECSET 12 sets the blink mode. */
    public void testDecsetModesDoNotToggleCursorBlinker() {
        withClientTerminalSized(3, 3);
        assertTrue(mTerminal.isCursorEnabled());
        assertFalse(mTerminal.isCursorBlinking());

        enterString("\033[?7l\033[?8h\033[?9h");
        assertEquals(0, mClient.cursorStateChanges.size());
        assertTrue(mTerminal.isCursorEnabled());

        enterString("\033[?12h");
        assertTrue(mTerminal.isCursorBlinking());
        assertEquals(0, mClient.cursorStateChanges.size());
        enterString("\033[?12l");
        assertFalse(mTerminal.isCursorBlinking());
        assertEquals(0, mClient.cursorStateChanges.size());

        // DECSET 25 still reports cursor visibility changes.
        enterString("\033[?25l");
        assertEquals(1, mClient.cursorStateChanges.size());
        assertFalse(mClient.cursorStateChanges.get(0));
        assertFalse(mTerminal.isCursorEnabled());
    }

    /** DECRQSS reports the current DECSCUSR style and blink mode. */
    public void testDecrqssReportsCursorStyle() {
        withTerminalSized(3, 3);
        assertEnteringStringGivesResponse("\033P$q q\033\\", "\033P1$r2 q\033\\");

        enterString("\033[1 q");
        assertEnteringStringGivesResponse("\033P$q q\033\\", "\033P1$r1 q\033\\");
        enterString("\033[4 q");
        assertEnteringStringGivesResponse("\033P$q q\033\\", "\033P1$r4 q\033\\");
        enterString("\033[5 q");
        assertEnteringStringGivesResponse("\033P$q q\033\\", "\033P1$r5 q\033\\");
        enterString("\033[6 q");
        assertEnteringStringGivesResponse("\033P$q q\033\\", "\033P1$r6 q\033\\");
        enterString("\033[0 q");
        assertEnteringStringGivesResponse("\033P$q q\033\\", "\033P1$r2 q\033\\");
    }

    /** A new session client updates the default style without discarding a style chosen by the application. */
    public void testUpdateClientKeepsRequestedCursorStyle() {
        withClientTerminalSized(3, 3);
        mClient.cursorStyle = TerminalEmulator.TERMINAL_CURSOR_STYLE_UNDERLINE;
        mTerminal.updateTerminalSessionClient(mClient);
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_UNDERLINE, mTerminal.getCursorStyle());

        enterString("\033[5 q");
        RecordingClient newClient = new RecordingClient();
        newClient.cursorStyle = TerminalEmulator.TERMINAL_CURSOR_STYLE_BLOCK;
        mTerminal.updateTerminalSessionClient(newClient);
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_BAR, mTerminal.getCursorStyle());
        assertTrue(mTerminal.isCursorBlinking());

        // After the application returns to the default, a later client change applies its style.
        enterString("\033[0 q");
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_BLOCK, mTerminal.getCursorStyle());
        RecordingClient thirdClient = new RecordingClient();
        thirdClient.cursorStyle = TerminalEmulator.TERMINAL_CURSOR_STYLE_UNDERLINE;
        mTerminal.updateTerminalSessionClient(thirdClient);
        assertEquals(TerminalEmulator.TERMINAL_CURSOR_STYLE_UNDERLINE, mTerminal.getCursorStyle());
    }

}
