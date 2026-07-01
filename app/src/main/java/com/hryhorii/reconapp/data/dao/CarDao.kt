package com.hryhorii.reconapp.data.dao

import androidx.room.*
import com.hryhorii.reconapp.data.entity.Car
import com.hryhorii.reconapp.data.entity.CarStatus
import com.hryhorii.reconapp.data.entity.StatusHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface CarDao {

    @Insert
    suspend fun insert(car: Car): Long

    @Update
    suspend fun update(car: Car)

    @Query("SELECT * FROM cars ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Car>>

    @Query("SELECT * FROM cars WHERE id = :carId")
    fun observeById(carId: Long): Flow<Car?>

    @Query("SELECT * FROM cars WHERE status != 'SOLD' ORDER BY intakeDate ASC")
    fun observeUnfinished(): Flow<List<Car>>

    /**
     * Free-text search across plate, VIN, make, model — this is what makes
     * editing a car fast regardless of which month it arrived or left in.
     */
    @Query(
        """
        SELECT * FROM cars
        WHERE plateNumber LIKE '%' || :query || '%'
           OR vin LIKE '%' || :query || '%'
           OR make LIKE '%' || :query || '%'
           OR model LIKE '%' || :query || '%'
        ORDER BY createdAt DESC
        """
    )
    fun search(query: String): Flow<List<Car>>

    /** Cars that reached the lot within a date range — independent of intake month. */
    @Query("SELECT * FROM cars WHERE lotDate BETWEEN :from AND :to ORDER BY lotDate ASC")
    fun observeReachedLotBetween(from: Long, to: Long): Flow<List<Car>>

    @Insert
    suspend fun insertStatusHistory(history: StatusHistory)

    @Transaction
    suspend fun changeStatus(car: Car, newStatus: CarStatus) {
        insertStatusHistory(StatusHistory(carId = car.id, oldStatus = car.status, newStatus = newStatus))
        update(car.copy(status = newStatus, updatedAt = System.currentTimeMillis()))
    }
}
