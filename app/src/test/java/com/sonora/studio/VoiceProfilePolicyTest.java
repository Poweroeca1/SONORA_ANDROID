package com.sonora.studio;

import org.junit.Test;
import static org.junit.Assert.*;

public class VoiceProfilePolicyTest {
    @Test public void blocksProfileWithoutExplicitPermission() {
        assertFalse(VoiceProfilePolicy.canCreateProfile(false, true));
    }

    @Test public void blocksProfileWithoutAudioSample() {
        assertFalse(VoiceProfilePolicy.canCreateProfile(true, false));
    }

    @Test public void allowsPreparationOnlyWhenBothConditionsAreMet() {
        assertTrue(VoiceProfilePolicy.canCreateProfile(true, true));
    }
}
