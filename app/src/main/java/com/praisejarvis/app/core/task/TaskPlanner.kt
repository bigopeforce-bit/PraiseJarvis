package com.praisejarvis.app.core.task

data class TaskStep(val id: String, val description: String, val requiresConfirmation: Boolean = true)

data class TaskPlan(val goal: String, val steps: List<TaskStep>)

/** Task planning/execution contracts. Execution must be permission-gated and user-visible. */
interface TaskPlanner {
    suspend fun plan(goal: String): TaskPlan
}
