package com.haloclient.client.util;

import org.lwjgl.sdl.SDLScancode;

/**
 * Minecraft 26.3+ reports keys as SDL scancodes. Unlike GLFW key codes, the digit
 * keys are not laid out 0..9: 1..9 come first and 0 comes last, on both the top
 * row and the keypad.
 */
public final class Keys {
    private Keys() {}

    /** Digit 0-9 for a top-row number key, or -1. */
    public static int topRowDigit(int scancode) {
        if (scancode == SDLScancode.SDL_SCANCODE_0) return 0;
        if (scancode >= SDLScancode.SDL_SCANCODE_1 && scancode <= SDLScancode.SDL_SCANCODE_9) {
            return scancode - SDLScancode.SDL_SCANCODE_1 + 1;
        }
        return -1;
    }

    /** Digit 0-9 for a keypad number key, or -1. */
    public static int keypadDigit(int scancode) {
        if (scancode == SDLScancode.SDL_SCANCODE_KP_0) return 0;
        if (scancode >= SDLScancode.SDL_SCANCODE_KP_1 && scancode <= SDLScancode.SDL_SCANCODE_KP_9) {
            return scancode - SDLScancode.SDL_SCANCODE_KP_1 + 1;
        }
        return -1;
    }

    /** Digit 0-9 for a top-row or keypad number key, or -1. */
    public static int digit(int scancode) {
        int d = topRowDigit(scancode);
        return d >= 0 ? d : keypadDigit(scancode);
    }
}
