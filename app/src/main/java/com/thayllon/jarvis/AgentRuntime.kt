package com.thayllon.jarvis

enum class StepState { WAITING, NEEDS_CONFIRMATION, RUNNING, VERIFIED, ATTEMPTED, FAILED }

data class RuntimeStep(val step: JarvisStep, var state: StepState = StepState.WAITING, var evidence: String = "")

class AgentRuntime(plan: JarvisPlan) {
    val goal: String = plan.goal
    private val steps = plan.steps.map { RuntimeStep(it) }.toMutableList()

    @Synchronized
    fun snapshot(): List<RuntimeStep> = steps.map { it.copy() }

    @Synchronized
    fun begin(stepId: Int, userConfirmed: Boolean): Boolean {
        val item = steps.firstOrNull { it.step.id == stepId } ?: return false
        if (item.state != StepState.WAITING && item.state != StepState.NEEDS_CONFIRMATION) return false
        if (item.step.requiresConfirmation && !userConfirmed) {
            item.state = StepState.NEEDS_CONFIRMATION
            return false
        }
        if (steps.takeWhile { it.step.id != stepId }.any { it.state != StepState.VERIFIED && it.state != StepState.ATTEMPTED }) return false
        item.state = StepState.RUNNING
        return true
    }

    @Synchronized
    fun verify(stepId: Int, success: Boolean, evidence: String, verified: Boolean = true): Boolean {
        val item = steps.firstOrNull { it.step.id == stepId } ?: return false
        if (item.state != StepState.RUNNING || evidence.isBlank()) {
            item.state = StepState.FAILED
            item.evidence = "Sem evidência suficiente para confirmar."
            return false
        }
        item.state = when { !success -> StepState.FAILED; verified -> StepState.VERIFIED; else -> StepState.ATTEMPTED }
        item.evidence = evidence.take(500)
        return success
    }

    @Synchronized
    fun isComplete(): Boolean = steps.isNotEmpty() && steps.all { it.state == StepState.VERIFIED }

    @Synchronized
    fun report(): String = steps.joinToString("\n") {
        "${it.step.id}. ${it.step.title}: ${it.state} — ${it.evidence}"
    }
}
