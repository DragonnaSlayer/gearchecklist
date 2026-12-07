package com.gearchecklist.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgressRulesTest {

    private static ProgressEntry entry(ItemStatus status, StatusOrigin origin) {
        return new ProgressEntry(status, origin);
    }

    @Test
    void autoObtainMarksPendingAsObtainedWithAutoOrigin() {
        assertEquals(entry(ItemStatus.OBTAINED, StatusOrigin.AUTO),
                ProgressRules.autoObtain(ProgressEntry.DEFAULT));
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

    @Test
    void manualUncheckSurvivesLaterAutoDetection() {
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
        assertEquals(entry(ItemStatus.OBTAINED, StatusOrigin.AUTO),
                ProgressRules.autoObtain(ProgressRules.resetToAuto()));
    }

    @Test
    void markObtainedIsManualEvenIfItWasAutomatic() {
        assertEquals(entry(ItemStatus.OBTAINED, StatusOrigin.MANUAL),
                ProgressRules.markObtained(entry(ItemStatus.OBTAINED, StatusOrigin.AUTO)));
    }

    @Test
    void markPendingIsManualSoDetectionDoesNotMarkItAgain() {
        ProgressEntry pending = ProgressRules.markPending(entry(ItemStatus.OBTAINED, StatusOrigin.AUTO));
        assertEquals(entry(ItemStatus.PENDING, StatusOrigin.MANUAL), pending);
        assertEquals(pending, ProgressRules.autoObtain(pending));
    }
}
