package com.harsh.wakelock.model

/**
 * Abstraction for alarm verification and cycle intervals so production timing
 * and fast test intervals can be swapped cleanly.
 */
interface TimingProvider {
    val snoozeVerificationDurationMillis: Long
    val recheckCycleDurationMillis: Long
}

object ProductionTimingProvider : TimingProvider {
    override val snoozeVerificationDurationMillis: Long = 5 * 60 * 1000L
    override val recheckCycleDurationMillis: Long = 20 * 60 * 1000L
}

class FastTestTimingProvider(
    snoozeSeconds: Long = 30L,
    recheckSeconds: Long = 60L
) : TimingProvider {
    override val snoozeVerificationDurationMillis: Long = snoozeSeconds * 1000L
    override val recheckCycleDurationMillis: Long = recheckSeconds * 1000L
}

object TimingProviderFactory {
    fun forConfig(testModeEnabled: Boolean): TimingProvider {
        return if (testModeEnabled) {
            FastTestTimingProvider()
        } else {
            ProductionTimingProvider
        }
    }
}

