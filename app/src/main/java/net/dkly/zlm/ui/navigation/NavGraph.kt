package net.dkly.zlm.ui.navigation

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import net.dkly.zlm.data.repository.CheckInRepository
import net.dkly.zlm.ui.screens.addcategory.AddCategoryScreen
import net.dkly.zlm.ui.screens.addcategory.AddCategoryViewModel
import net.dkly.zlm.ui.screens.category.CategoryDetailScreen
import net.dkly.zlm.ui.screens.category.CategoryDetailViewModel
import net.dkly.zlm.ui.screens.editcategory.EditCategoryScreen
import net.dkly.zlm.ui.screens.editcategory.EditCategoryViewModel
import net.dkly.zlm.ui.screens.home.HomeScreen
import net.dkly.zlm.ui.screens.home.HomeViewModel

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object AddCategory : Screen("add_category")
    data object CategoryDetail : Screen("category/{categoryId}") {
        fun createRoute(categoryId: Long) = "category/$categoryId"
    }
    data object EditCategory : Screen("edit_category/{categoryId}") {
        fun createRoute(categoryId: Long) = "edit_category/$categoryId"
    }
}

@Composable
fun NavGraph(
    navController: NavHostController,
    repository: CheckInRepository,
    prefs: SharedPreferences,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        composable(Screen.Home.route) {
            val viewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.Factory(repository, prefs)
            )
            HomeScreen(
                viewModel = viewModel,
                onCategoryClick = { categoryId ->
                    navController.navigate(Screen.CategoryDetail.createRoute(categoryId))
                },
                onAddCategoryClick = {
                    navController.navigate(Screen.AddCategory.route)
                }
            )
        }

        composable(Screen.AddCategory.route) {
            val context = LocalContext.current
            val viewModel: AddCategoryViewModel = viewModel(
                factory = AddCategoryViewModel.Factory(repository, context)
            )
            AddCategoryScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.CategoryDetail.route,
            arguments = listOf(
                navArgument("categoryId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val categoryId = backStackEntry.arguments?.getLong("categoryId") ?: return@composable
            val viewModel: CategoryDetailViewModel = viewModel(
                factory = CategoryDetailViewModel.Factory(categoryId, repository)
            )
            CategoryDetailScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onEditCategory = { id ->
                    navController.navigate(Screen.EditCategory.createRoute(id))
                }
            )
        }

        composable(
            route = Screen.EditCategory.route,
            arguments = listOf(
                navArgument("categoryId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val categoryId = backStackEntry.arguments?.getLong("categoryId") ?: return@composable
            val context = LocalContext.current
            val viewModel: EditCategoryViewModel = viewModel(
                factory = EditCategoryViewModel.Factory(categoryId, repository, context)
            )
            EditCategoryScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
