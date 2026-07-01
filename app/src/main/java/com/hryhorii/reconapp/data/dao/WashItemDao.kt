package com.hryhorii.reconapp.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.hryhorii.reconapp.data.entity.WashItem
import kotlinx.coroutines.flow.Flow

@Dao
interface WashItemDao {

    @Insert
    suspend fun insert(item: WashItem): Long

    @Delete
    suspend fun delete(item: WashItem)

    @Query("SELECT * FROM wash_items WHERE carId = :carId ORDER BY createdAt ASC")
    fun observeForCar(carId: Long): Flow<List<WashItem>>

    @Query("SELECT COALESCE(SUM(price), 0.0) FROM wash_items WHERE carId = :carId")
    fun observeItemsTotal(carId: Long): Flow<Double>
}
