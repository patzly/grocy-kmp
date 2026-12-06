package com.patrickzedler.grocy.core.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

/**
 * What the user did offline to tasks, the meal plan, chores and batteries and the server has not
 * taken yet, and the executions it discarded; the shopping list's queue is in [ShoppingListDao].
 */
@Dao
interface PendingDao {

    @Query("SELECT * FROM pending_task_done")
    suspend fun pendingTaskDone(): List<PendingTaskDoneEntity>

    @Query("SELECT * FROM pending_task_done")
    fun observePendingTaskDone(): Flow<List<PendingTaskDoneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingTaskDone(pending: PendingTaskDoneEntity)

    /** Forgets what the server took; only if the user did not change it again since. */
    @Query(
        "DELETE FROM pending_task_done WHERE task_id = :taskId AND done = :done " +
            "AND done_time IS :doneTime",
    )
    suspend fun deletePendingTaskDone(taskId: Int, done: Boolean, doneTime: String?)

    @Query("DELETE FROM pending_task_done WHERE task_id = :taskId")
    suspend fun deletePendingTaskDoneOf(taskId: Int)

    @Query("SELECT * FROM pending_task_done WHERE task_id = :taskId")
    suspend fun pendingTaskDoneOf(taskId: Int): PendingTaskDoneEntity?

    @Query("SELECT * FROM pending_meal_plan_done")
    suspend fun pendingMealPlanDone(): List<PendingMealPlanDoneEntity>

    @Query("SELECT * FROM pending_meal_plan_done")
    fun observePendingMealPlanDone(): Flow<List<PendingMealPlanDoneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingMealPlanDone(pending: PendingMealPlanDoneEntity)

    /** Forgets what the server took; only if the user did not change it again since. */
    @Query("DELETE FROM pending_meal_plan_done WHERE entry_id = :entryId AND done = :done")
    suspend fun deletePendingMealPlanDone(entryId: Int, done: Boolean)

    @Query("DELETE FROM pending_meal_plan_done WHERE entry_id = :entryId")
    suspend fun deletePendingMealPlanDoneOf(entryId: Int)

    @Query("SELECT * FROM pending_meal_plan_done WHERE entry_id = :entryId")
    suspend fun pendingMealPlanDoneOf(entryId: Int): PendingMealPlanDoneEntity?

    /** In the order they were tracked, which is the order they are sent in. */
    @Query("SELECT * FROM pending_chore_executions ORDER BY id")
    suspend fun pendingChoreExecutions(): List<PendingChoreExecutionEntity>

    @Query("SELECT * FROM pending_chore_executions ORDER BY id")
    fun observePendingChoreExecutions(): Flow<List<PendingChoreExecutionEntity>>

    @Insert
    suspend fun insertPendingChoreExecution(pending: PendingChoreExecutionEntity): Long

    @Query("DELETE FROM pending_chore_executions WHERE id = :id")
    suspend fun deletePendingChoreExecution(id: Long)

    /** In the order they were tracked, which is the order they are sent in. */
    @Query("SELECT * FROM pending_charge_cycles ORDER BY id")
    suspend fun pendingChargeCycles(): List<PendingChargeCycleEntity>

    @Query("SELECT * FROM pending_charge_cycles ORDER BY id")
    fun observePendingChargeCycles(): Flow<List<PendingChargeCycleEntity>>

    @Insert
    suspend fun insertPendingChargeCycle(pending: PendingChargeCycleEntity): Long

    @Query("DELETE FROM pending_charge_cycles WHERE id = :id")
    suspend fun deletePendingChargeCycle(id: Long)

    @Query("SELECT * FROM pending_execution_undos WHERE kind = :kind")
    suspend fun pendingUndos(kind: String): List<PendingExecutionUndoEntity>

    @Query("SELECT * FROM pending_execution_undos WHERE kind = :kind")
    fun observePendingUndos(kind: String): Flow<List<PendingExecutionUndoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingUndo(pending: PendingExecutionUndoEntity)

    @Query("DELETE FROM pending_execution_undos WHERE kind = :kind AND execution_id = :executionId")
    suspend fun deletePendingUndo(kind: String, executionId: Int)

    @Query("SELECT * FROM discarded_executions ORDER BY id")
    fun observeDiscardedExecutions(): Flow<List<DiscardedExecutionEntity>>

    @Insert
    suspend fun insertDiscardedExecution(discarded: DiscardedExecutionEntity): Long

    @Query("DELETE FROM discarded_executions WHERE id IN (:ids)")
    suspend fun deleteDiscardedExecutions(ids: List<Long>)
}
