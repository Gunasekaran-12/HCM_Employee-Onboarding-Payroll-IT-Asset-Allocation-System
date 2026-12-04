# Employee Lifecycle Control Tower Engine

## Architecture (`com.company.hcm.lifecycle`)
1. **Stage Synchronization (`LifecycleStage`)**: Tracks every onboarding workflow (`PRE_JOINING -> ONBOARDING -> ACTIVE_SERVICE`) and computes a deterministic **Readiness Score (0–100)**.
2. **Readiness Score Formula**:
   - `COMPLETED`: `100`; `REJECTED`: `0`
   - Active workflow: `20 + (completedTasks / totalTasks) * 80 - min(35, overdueSlaTasks * 8) - min(35, blockedTasks * 10)`, clamped `[0, 100]`.
3. **Prerequisite Task Dependencies (`LifecycleTaskDependency`)**:
   - Links a dependent task to a prerequisite task within the same workflow (`POST /api/v1/lifecycle/dependencies`).
   - Direct cycles and cross-workflow links are rejected (`409` / `400`).
   - `OnboardingService.updateTask` enforces `verifyTaskPrerequisitesCompleted(taskId)` and throws `ConflictException` (`409`) if prerequisites remain incomplete; completing a prerequisite automatically unblocks downstream tasks.
4. **SLA & Department Bottleneck Detection**:
   - Evaluates `slaDueAt` and `dueDate` against current timestamps to highlight overdue tasks and aggregate open/blocked/overdue counts per department (`HR`, `Finance`, `IT & Infrastructure`).
