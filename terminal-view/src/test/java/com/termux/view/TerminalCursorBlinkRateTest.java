package com.termux.view;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class TerminalCursorBlinkRateTest {

    /** When the user did not set a rate, an application requested blink uses the default rate. */
    @Test
    public void testResolveCursorBlinkRate() {
        assertEquals(500, TerminalView.TERMINAL_CURSOR_BLINK_RATE_DEFAULT);
        assertEquals(500, TerminalView.resolveCursorBlinkRate(0));
        assertEquals(500, TerminalView.resolveCursorBlinkRate(99));
        assertEquals(500, TerminalView.resolveCursorBlinkRate(2001));
        assertEquals(100, TerminalView.resolveCursorBlinkRate(100));
        assertEquals(250, TerminalView.resolveCursorBlinkRate(250));
        assertEquals(2000, TerminalView.resolveCursorBlinkRate(2000));
    }

}
