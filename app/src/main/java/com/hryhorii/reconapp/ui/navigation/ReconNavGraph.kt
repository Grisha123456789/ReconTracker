package com.hryhorii.reconapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hryhorii.reconapp.data.repository.ReconRepository
import com.hryhorii.reconapp.ui.screens.AddCarScreen
import com.hryhorii.reconapp.ui.screens.CarDetailScreen
import com.hryhorii.reconapp.ui.screens.CarListScreen
import com.hryhorii.reconapp.ui.viewmodel.AddCarViewModel
import com.hryhorii.reconapp.ui.viewmodel.CarDetailViewModel
import com.hryhorii.reconapp.ui.viewmodel.CarListViewModel
import com.hryhorii.reconapp.ui.viewmodel.ReconViewModelFactory

object Routes {
    const val CAR_LIST = "car_list"
    const val ADD_CAR = "add_car"
    const val CAR_DETAIL = "car_detail/{carId}"
    fun carDetail(carId: Long) = "car_detail/$carId"
}

@Composable
fun ReconNavGraph(repository: ReconRepository) {
    val navController = rememberNavController()
    val factory = ReconViewModelFactory(repository)

    NavHost(navController = navController, startDestination = Routes.CAR_LIST) {
        composable(Routes.CAR_LIST) {
            val vm: CarListViewModel = viewModel(factory = factory)
            CarListScreen(
                viewModel = vm,
                onAddCar = { navController.navigate(Routes.ADD_CAR) },
                onOpenCar = { carId -> navController.navigate(Routes.carDetail(carId)) }
            )
        }
        composable(Routes.ADD_CAR) {
            val vm: AddCarViewModel = viewModel(factory = factory)
            AddCarScreen(
                viewModel = vm,
                onSaved = { carId ->
                    navController.navigate(Routes.carDetail(carId)) {
                        popUpTo(Routes.CAR_LIST)
                    }
                },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.CAR_DETAIL,
            arguments = listOf(navArgument("carId") { type = NavType.LongType })
        ) { backStackEntry ->
            val carId = backStackEntry.arguments?.getLong("carId") ?: return@composable
            val vm: CarDetailViewModel = viewModel(factory = factory)
            CarDetailScreen(carId = carId, viewModel = vm, onBack = { navController.popBackStack() })
        }
    }
}
