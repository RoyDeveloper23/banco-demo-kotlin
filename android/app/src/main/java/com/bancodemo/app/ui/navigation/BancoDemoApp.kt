package com.bancodemo.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.bancodemo.app.AppContainer
import com.bancodemo.app.ui.home.HomeScreen
import com.bancodemo.app.ui.home.HomeSection
import com.bancodemo.app.ui.home.HomeSectionScreen
import com.bancodemo.app.ui.home.HomeSectionViewModel
import com.bancodemo.app.ui.home.HomeViewModel
import com.bancodemo.app.ui.login.LoginScreen
import com.bancodemo.app.ui.login.LoginViewModel
import com.bancodemo.app.ui.movements.MovementDetailScreen
import com.bancodemo.app.ui.movements.MovementDetailViewModel
import com.bancodemo.app.ui.movements.MovementsScreenHost
import com.bancodemo.app.ui.movements.MovementsViewModel
import com.bancodemo.app.ui.transfers.ScheduledTransferDetailScreenHost
import com.bancodemo.app.ui.transfers.ScheduledTransferDetailViewModel
import com.bancodemo.app.ui.transfers.ScheduledTransfersScreenHost
import com.bancodemo.app.ui.transfers.ScheduledTransfersViewModel
import com.bancodemo.app.ui.transfers.CreateScheduledTransferScreenHost
import com.bancodemo.app.ui.transfers.CreateScheduledTransferViewModel
import kotlinx.serialization.Serializable

@Serializable
data object LoginRoute

@Serializable
data object HomeRoute

@Serializable
data class HomeSectionRoute(val section: String)

@Serializable
data object MovementsRoute

@Serializable
data class MovementDetailRoute(val movementId: String)

@Serializable
data object ScheduledTransfersRoute

@Serializable
data object CreateScheduledTransferRoute

@Serializable
data class ScheduledTransferDetailRoute(val transferId: String)

@Composable
fun BancoDemoApp(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = LoginRoute) {
        composable<LoginRoute> {
            val viewModel: LoginViewModel = viewModel(factory = LoginViewModel.factory(container.sessionRepository))
            LoginScreen(
                viewModel = viewModel,
                onLoggedIn = {
                    navController.navigate(HomeRoute) {
                        popUpTo(LoginRoute) { inclusive = true }
                    }
                },
            )
        }
        composable<HomeRoute> {
            val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(container.homeRepository))
            HomeScreen(
                viewModel = viewModel,
                onOpenMovements = { navController.navigate(MovementsRoute) },
                onOpenTransfers = { navController.navigate(ScheduledTransfersRoute) },
                onOpenSection = { section -> navController.navigate(HomeSectionRoute(section.name)) },
            )
        }
        composable<HomeSectionRoute> { entry ->
            val section = HomeSection.valueOf(entry.toRoute<HomeSectionRoute>().section)
            val viewModel: HomeSectionViewModel = viewModel(
                factory = HomeSectionViewModel.factory(section, container.homeRepository),
            )
            HomeSectionScreen(section = section, viewModel = viewModel, onBack = { navController.popBackStack() })
        }
        composable<MovementsRoute> {
            val viewModel: MovementsViewModel =
                viewModel(factory = MovementsViewModel.factory(container.movementsRepository))
            MovementsScreenHost(
                viewModel = viewModel,
                onOpenDetail = { id -> navController.navigate(MovementDetailRoute(id)) },
                onBack = { navController.popBackStack() },
            )
        }
        composable<MovementDetailRoute> { entry ->
            val route: MovementDetailRoute = entry.toRoute()
            val viewModel: MovementDetailViewModel = viewModel(
                factory = MovementDetailViewModel.factory(route.movementId, container.movementsRepository),
            )
            MovementDetailScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
        composable<ScheduledTransfersRoute> {
            val viewModel: ScheduledTransfersViewModel =
                viewModel(factory = ScheduledTransfersViewModel.factory(container.scheduledTransfersRepository))
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                viewModel.onScreenResumed()
            }
            ScheduledTransfersScreenHost(
                viewModel = viewModel,
                onCreateClick = { navController.navigate(CreateScheduledTransferRoute) },
                onOpenDetail = { id -> navController.navigate(ScheduledTransferDetailRoute(id)) },
                onBack = { navController.popBackStack() },
            )
        }
        composable<CreateScheduledTransferRoute> {
            val viewModel: CreateScheduledTransferViewModel =
                viewModel(factory = CreateScheduledTransferViewModel.factory(container.scheduledTransfersRepository))
            CreateScheduledTransferScreenHost(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
        composable<ScheduledTransferDetailRoute> { entry ->
            val route: ScheduledTransferDetailRoute = entry.toRoute()
            val viewModel: ScheduledTransferDetailViewModel = viewModel(
                factory = ScheduledTransferDetailViewModel.factory(
                    route.transferId,
                    container.scheduledTransfersRepository,
                ),
            )
            ScheduledTransferDetailScreenHost(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
