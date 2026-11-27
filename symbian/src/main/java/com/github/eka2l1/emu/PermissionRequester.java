package com.github.eka2l1.emu;

/**
 * Implemented by activities that host the emulator surface.  The native core
 * asks for runtime permissions (camera, microphone, location) from background
 * threads, so the request has to block until the user answers.
 */
public interface PermissionRequester {
    void requestPermissionsAndWait(String[] permissions) throws InterruptedException;
}
