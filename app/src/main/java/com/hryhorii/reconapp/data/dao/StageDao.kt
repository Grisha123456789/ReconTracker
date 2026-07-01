package com.hryhorii.reconapp.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.hryhorii.reconapp.data.entity.Stage
import com.hryhorii.reconapp.data.entity.WorkerRole
import kotlinx.coroutines.flow.Flow

@Dao
interface StageDao {

    @Insert
    suspend fun insert(stage: Stage): Long

    @Update
    suspend fun update(stage: Stage)

    @Query("SELECT * FROM stages WHERE carId = :carId ORDER BY date ASC")
    fun observeForCar(carId: Long): Flow<List<Stage>>

    @Query("SELECT * FROM stages WHERE carId = :carId AND role = :role ORDER BY date ASC")
    fun observeForCarAndRole(carId: Long, role: WorkerRole): Flow<List<Stage>>

    @Query("SELECT COALESCE(SUM(cost), 0.0) FROM stages WHERE carId = :carId")
    fun observeTotalCostForCar(carId: Long): Flow<Double>

    /** For the "how much did we pay this vendor this period" report. */
    @Query(
        """
        SELECT * FROM stages
        WHERE workerId = :workerId AND date BETWEEN :from AND :to
        ORDER BY date ASC
        """
    )
    fun observeForWorkerBetween(workerId: Long, from: Long, to: Long): Flow<List<Stage>>
}
