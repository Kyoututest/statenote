package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.NotebookRepository
import com.example.data.PdfManager
import com.example.data.PreferencesRepository
import com.example.data.SlateNoteDatabase
import com.example.model.AppThemeMode
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.theme.SlateNoteTheme
import com.example.ui.viewmodel.EditorViewModel
import com.example.ui.viewmodel.LibraryViewModel

private const val ROUTE_LIBRARY = "library"
private const val ROUTE_EDITOR = "editor/{notebookId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val db = SlateNoteDatabase.getInstance(applicationContext)
        val pdfManager = PdfManager(applicationContext)
        val repository = NotebookRepository(db, pdfManager)
        val prefsRepository = PreferencesRepository(applicationContext)

        setContent {
            SlateNoteApp(
                repository = repository,
                pdfManager = pdfManager,
                prefsRepository = prefsRepository,
                onThemeChanged = { isDark ->
                    val style = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }
            )
        }
    }
}

@Composable
fun SlateNoteApp(
    repository: NotebookRepository,
    pdfManager: PdfManager,
    prefsRepository: PreferencesRepository,
    onThemeChanged: (Boolean) -> Unit
) {
    val libraryViewModel: LibraryViewModel = viewModel(
        factory = viewModelFactory {
            initializer { LibraryViewModel(repository, prefsRepository) }
        }
    )
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val themeMode = libraryState.preferences.themeMode
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    LaunchedEffect(isDark) {
        onThemeChanged(isDark)
    }

    SlateNoteTheme(themeMode = themeMode) {
        val navController = rememberNavController()
        NavHost(
            navController = navController,
            startDestination = ROUTE_LIBRARY
        ) {
            composable(ROUTE_LIBRARY) {
                LibraryScreen(
                    uiState = libraryState,
                    viewModel = libraryViewModel,
                    onOpenNotebook = { notebookId ->
                        navController.navigate("editor/$notebookId")
                    }
                )
            }

            composable(
                route = ROUTE_EDITOR,
                arguments = listOf(navArgument("notebookId") { type = NavType.StringType })
            ) { backStackEntry ->
                val notebookId = backStackEntry.arguments?.getString("notebookId") ?: return@composable
                val editorViewModel: EditorViewModel = viewModel(
                    key = notebookId,
                    factory = viewModelFactory {
                        initializer {
                            EditorViewModel(
                                notebookId = notebookId,
                                repository = repository,
                                pdfManager = pdfManager,
                                prefsRepo = prefsRepository
                            )
                        }
                    }
                )
                val editorState by editorViewModel.uiState.collectAsStateWithLifecycle()
                EditorScreen(
                    uiState = editorState,
                    viewModel = editorViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
