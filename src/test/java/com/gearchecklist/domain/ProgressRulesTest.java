package com.gearchecklist.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgressRulesTest {

    private static ProgressEntry entry(ItemStatus status, StatusOrigin origin) {
        return new ProgressEntry(status, origin);
    }

    // --- Detección automática ---

    @Test
    void autoObtainMarksPendingAsObtainedWithAutoOrigin() {
        ProgressEntry result = ProgressRules.autoObtain(ProgressEntry.DEFAULT);
        assertEquals(entry(ItemStatus.OBTAINED, StatusOrigin.AUTO), result);
    }

    @Test
    void autoObtainNeverOverridesManualPending() {
        ProgressEntry manualPending = entry(ItemStatus.PENDING, StatusOrigin.MANUAL);
        assertEquals(manualPending, ProgressRules.autoObtain(manualPending));
    }

    @Test
    void autoObtainNeverOverridesManualExcluded() {
        ProgressEntry manualExcluded = entry(ItemStatus.EXCLUDED, StatusOrigin.MANUAL);
        assertEquals(manualExcluded, ProgressRules.autoObtain(manualExcluded));
    }

    @Test
    void autoObtainNeverTouchesExcludedEvenWithoutManualOrigin() {
        ProgressEntry excluded = entry(ItemStatus.EXCLUDED, StatusOrigin.NONE);
        assertEquals(excluded, ProgressRules.autoObtain(excluded));
    }

    @Test
    void autoObtainLeavesAutoObtainedUnchanged() {
        ProgressEntry auto = entry(ItemStatus.OBTAINED, StatusOrigin.AUTO);
        assertEquals(auto, ProgressRules.autoObtain(auto));
    }

    // --- Clic izquierdo: conseguido ---

    @Test
    void toggleObtainedFromPendingBecomesObtainedManual() {
        assertEquals(entry(ItemStatus.OBTAINED, StatusOrigin.MANUAL),
                ProgressRules.toggleObtained(ProgressEntry.DEFAULT));
    }

    @Test
    void toggleObtainedFromObtainedBecomesPendingManual() {
        assertEquals(entry(ItemStatus.PENDING, StatusOrigin.MANUAL),
                ProgressRules.toggleObtained(entry(ItemStatus.OBTAINED, StatusOrigin.AUTO)));
    }

    @Test
    void toggleObtainedFromExcludedBecomesObtainedManual() {
        assertEquals(entry(ItemStatus.OBTAINED, StatusOrigin.MANUAL),
                ProgressRules.toggleObtained(entry(ItemStatus.EXCLUDED, StatusOrigin.MANUAL)));
    }

    // --- Clic derecho: descartado ---

    @Test
    void toggleExcludedFromPendingBecomesExcludedManual() {
        assertEquals(entry(ItemStatus.EXCLUDED, StatusOrigin.MANUAL),
                ProgressRules.toggleExcluded(ProgressEntry.DEFAULT));
    }

    @Test
    void toggleExcludedFromExcludedBecomesPendingManual() {
        assertEquals(entry(ItemStatus.PENDING, StatusOrigin.MANUAL),
                ProgressRules.toggleExcluded(entry(ItemStatus.EXCLUDED, StatusOrigin.MANUAL)));
    }

    @Test
    void toggleExcludedFromObtainedBecomesExcludedManual() {
        assertEquals(entry(ItemStatus.EXCLUDED, StatusOrigin.MANUAL),
                ProgressRules.toggleExcluded(entry(ItemStatus.OBTAINED, StatusOrigin.AUTO)));
    }

    // --- Interacción entre reglas ---

    @Test
    void manualUncheckSurvivesLaterAutoDetection() {
        // Tenías el ítem como ✓ automático y lo desmarcas a mano:
        // aunque sigas teniéndolo, la detección no debe volver a marcarlo.
        ProgressEntry afterUncheck = ProgressRules.toggleObtained(entry(ItemStatus.OBTAINED, StatusOrigin.AUTO));
        assertEquals(entry(ItemStatus.PENDING, StatusOrigin.MANUAL), afterUncheck);
        assertEquals(afterUncheck, ProgressRules.autoObtain(afterUncheck));
    }

    @Test
    void resetToAutoReturnsDefaultEntry() {
        assertEquals(ProgressEntry.DEFAULT, ProgressRules.resetToAuto());
        assertTrue(ProgressRules.resetToAuto().isDefault());
    }

    @Test
    void resetToAutoLetsDetectionMarkTheItemAgain() {
        ProgressEntry reset = ProgressRules.resetToAuto();
        assertEquals(entry(ItemStatus.OBTAINED, StatusOrigin.AUTO), ProgressRules.autoObtain(reset));
    }
}
