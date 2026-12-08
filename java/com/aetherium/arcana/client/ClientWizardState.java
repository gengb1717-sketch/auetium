package com.aetherium.arcana.client;

import com.aetherium.arcana.magic.WizardData;

public final class ClientWizardState {
    private static volatile WizardData current = WizardData.INITIAL;

    public static WizardData get() {
        return current;
    }

    public static void set(WizardData data) {
        current = data != null ? data : WizardData.INITIAL;
    }
}
