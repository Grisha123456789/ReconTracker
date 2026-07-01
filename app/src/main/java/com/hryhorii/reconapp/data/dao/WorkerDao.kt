package com.hryhorii.reconapp.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.hryhorii.reconapp.data.entity.Worker
import com.hryhorii.reconapp.data.entity.WorkerRole
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkerDao {

    @Insert
    suspend fun insert(worker: Worker): Long

    @Update
    suspend fun update(worker: Worker)

    /** Feeds the "choose from list or add new" picker for a given role tab. */
    @Query("SELECT * FROM workers WHERE role = :role AND active = 1 ORDER BY name ASC")
    fun observeByRole(role: WorkerRole): Flow<List<Worker>>

    @Query("SELECT * FROM workers ORDER BY role, name ASC")
    fun observeAll(): Flow<List<Worker>>
}
