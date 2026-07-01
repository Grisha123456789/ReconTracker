package com.hryhorii.reconapp.data.repository

import com.hryhorii.reconapp.data.AppDatabase
import com.hryhorii.reconapp.data.entity.*
import kotlinx.coroutines.flow.Flow

/**
 * Single entry point the UI layer talks to. Keeps ViewModels from knowing
 * about individual DAOs and gives us one place to add cross-entity logic
 * (e.g. "adding a Stage also bumps Car.updatedAt").
 */
class ReconRepository(private val db: AppDatabase) {

    // --- Cars ---
    fun observeCars(): Flow<List<Car>> = db.carDao().observeAll()
    fun observeUnfinishedCars(): Flow<List<Car>> = db.carDao().observeUnfinished()
    fun observeCar(carId: Long): Flow<Car?> = db.carDao().observeById(carId)
    fun searchCars(query: String): Flow<List<Car>> = db.carDao().search(query)
    fun observeCarsReachedLot(from: Long, to: Long): Flow<List<Car>> = db.carDao().observeReachedLotBetween(from, to)

    suspend fun addCar(car: Car): Long = db.carDao().insert(car)
    suspend fun updateCar(car: Car) = db.carDao().update(car.copy(updatedAt = System.currentTimeMillis()))
    suspend fun changeStatus(car: Car, newStatus: CarStatus) = db.carDao().changeStatus(car, newStatus)

    // --- Workers ---
    fun observeWorkers(): Flow<List<Worker>> = db.workerDao().observeAll()
    fun observeWorkersByRole(role: WorkerRole): Flow<List<Worker>> = db.workerDao().observeByRole(role)
    suspend fun addWorker(name: String, role: WorkerRole): Long = db.workerDao().insert(Worker(name = name, role = role))

    // --- Stages (work entries) ---
    fun observeStages(carId: Long): Flow<List<Stage>> = db.stageDao().observeForCar(carId)
    fun observeStagesByRole(carId: Long, role: WorkerRole): Flow<List<Stage>> = db.stageDao().observeForCarAndRole(carId, role)
    fun observeTotalCost(carId: Long): Flow<Double> = db.stageDao().observeTotalCostForCar(carId)

    suspend fun addStage(
        carId: Long,
        workerId: Long?,
        role: WorkerRole,
        descriptionOriginal: String,
        descriptionPl: String,
        cost: Double?
    ): Long = db.stageDao().insert(
        Stage(
            carId = carId,
            workerId = workerId,
            role = role,
            descriptionOriginal = descriptionOriginal,
            descriptionPl = descriptionPl,
            cost = cost
        )
    )

    // --- Wash checklist (reserved/flexible, see WashItem doc comment) ---
    fun observeWashItems(carId: Long): Flow<List<WashItem>> = db.washItemDao().observeForCar(carId)
    fun observeWashItemsTotal(carId: Long): Flow<Double> = db.washItemDao().observeItemsTotal(carId)
    suspend fun addWashItem(carId: Long, name: String, price: Double?): Long =
        db.washItemDao().insert(WashItem(carId = carId, name = name, price = price))
    suspend fun deleteWashItem(item: WashItem) = db.washItemDao().delete(item)

    // --- Photos ---
    fun observePhotos(carId: Long): Flow<List<Photo>> = db.photoDao().observeForCar(carId)
    suspend fun addPhoto(carId: Long, stageId: Long?, type: PhotoType, filePath: String): Long =
        db.photoDao().insert(Photo(carId = carId, stageId = stageId, type = type, filePath = filePath))
}
