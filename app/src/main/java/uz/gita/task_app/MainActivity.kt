package uz.gita.task_app

import android.Manifest
import android.app.Application
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import uz.gita.task_app.ads.Ads
import uz.gita.task_app.ads.BannerAd
import uz.gita.task_app.ads.findActivity
import uz.gita.task_app.data.Task
import uz.gita.task_app.ui.Card
import uz.gita.task_app.ui.FocusScreen
import uz.gita.task_app.ui.FocusViewModel
import uz.gita.task_app.ui.Gray
import uz.gita.task_app.ui.NoteEditor
import uz.gita.task_app.ui.NotesScreen
import uz.gita.task_app.ui.RejaTheme
import uz.gita.task_app.ui.TaskSheet
import uz.gita.task_app.ui.TasksScreen
import uz.gita.task_app.ui.TasksViewModel
import uz.gita.task_app.ui.Tomato
import uz.gita.task_app.ui.TomatoSoft

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge(SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        Ads.start(this)
        setContent {
            RejaTheme {
                val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
                LaunchedEffect(Unit) { if (Build.VERSION.SDK_INT >= 33) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS) }
                val application = LocalContext.current.applicationContext as Application
                val tasksVm: TasksViewModel = viewModel { TasksViewModel(application) }
                val focusVm: FocusViewModel = viewModel { FocusViewModel(application) }
                val nav = rememberNavController()
                val route = nav.currentBackStackEntryAsState().value?.destination?.route
                val snackbar = remember { SnackbarHostState() }
                var editing by remember { mutableStateOf<Task?>(null) }
                val tabs = listOf(
                    Triple("tasks", Icons.Rounded.CheckCircle, R.string.tab_tasks),
                    Triple("notes", Icons.Rounded.StickyNote2, R.string.tab_notes),
                    Triple("focus", Icons.Rounded.Timer, R.string.tab_focus),
                )
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbar) },
                    bottomBar = {
                        if (route in tabs.map { it.first } && !WindowInsets.isImeVisible) Column {
                            BannerAd()
                            NavigationBar(containerColor = Card) {
                                tabs.forEach { (r, icon, label) ->
                                    NavigationBarItem(
                                        selected = route == r,
                                        onClick = { if (route != r) nav.navigate(r) { popUpTo("tasks") { saveState = true }; launchSingleTop = true; restoreState = true } },
                                        icon = { Icon(icon, null) }, label = { Text(stringResource(label)) },
                                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Tomato, selectedTextColor = Tomato, indicatorColor = TomatoSoft, unselectedIconColor = Gray, unselectedTextColor = Gray),
                                    )
                                }
                            }
                        }
                    },
                    containerColor = uz.gita.task_app.ui.Bg,
                ) { pad ->
                    NavHost(nav, "tasks", Modifier.padding(bottom = pad.calculateBottomPadding()), enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
                        composable("tasks") { TasksScreen(tasksVm, snackbar) { editing = it } }
                        composable("notes") { NotesScreen { nav.navigate("note/$it") } }
                        composable("focus") { FocusScreen(focusVm) }
                        composable("note/{id}", listOf(navArgument("id") { type = NavType.LongType })) { e ->
                            NoteEditor(e.arguments!!.getLong("id")) { Ads.onBreak(this@MainActivity.findActivity()) { nav.popBackStack() } }
                        }
                    }
                }
                val lists by tasksVm.ui.collectAsState()
                editing?.let { t -> TaskSheet(t, lists.lists, onDismiss = { editing = null }, onSave = tasksVm::save, onDelete = tasksVm::delete) }
            }
        }
    }
}
