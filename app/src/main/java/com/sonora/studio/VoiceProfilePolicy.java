package com.sonora.studio;

/** Consent gate for any future voice-profile upload or training operation. */
public final class VoiceProfilePolicy {
    private VoiceProfilePolicy() {}

    public static boolean canCreateProfile(boolean permissionConfirmed, boolean sampleSelected) {
        return permissionConfirmed && sampleSelected;
    }
}
