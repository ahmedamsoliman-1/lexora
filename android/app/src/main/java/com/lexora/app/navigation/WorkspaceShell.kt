package com.lexora.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lexora.app.core.designsystem.LocalLexoraColors
import com.lexora.app.core.designsystem.Spacing
import com.lexora.app.core.model.AuthUser
import com.lexora.app.core.model.Project
import com.lexora.app.core.prefs.Preferences
import com.lexora.app.core.prefs.ThemeMode
import com.lexora.app.core.ui.LocalHasBottomBar
import com.lexora.app.core.ui.LexoraWordmark
import com.lexora.app.feature.blocks.BlockEditorScreen
import com.lexora.app.feature.blocks.BlocksScreen
import com.lexora.app.feature.favorites.FavoritesScreen
import com.lexora.app.feature.home.HomeScreen
import com.lexora.app.feature.projects.ProjectDetailScreen
import com.lexora.app.feature.projects.ProjectsScreen
import com.lexora.app.feature.prompts.PromptEditorScreen
import com.lexora.app.feature.prompts.PromptsScreen
import com.lexora.app.feature.settings.SettingsScreen
import kotlinx.coroutines.launch

@Composable
fun WorkspaceShell(
    user: AuthUser,
    preferences: Preferences,
    syncStatus: SyncStatus,
    onUpdatePreferences: ((Preferences) -> Preferences) -> Unit,
    onResetPreferences: () -> Unit,
    onSignOut: () -> Unit,
    shellViewModel: ShellViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val routePattern = backStack?.destination?.route
    val baseRoute = routePattern?.substringBefore("?") ?: "home"
    val showBottomBar = baseRoute in setOf("home", "prompts", "projects", "blocks")

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val shellState by shellViewModel.state.collectAsStateWithLifecycle()
    var paletteOpen by rememberSaveable { mutableStateOf(false) }
    val colors = LocalLexoraColors.current

    LaunchedEffect(Unit) { shellViewModel.refresh() }
    LaunchedEffect(drawerState.isOpen) { if (drawerState.isOpen) shellViewModel.refresh() }
    LaunchedEffect(paletteOpen) { if (paletteOpen) shellViewModel.refresh() }

    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }
    val navigate: (String) -> Unit = { target ->
        scope.launch { drawerState.close() }
        navController.navigate(target) { launchSingleTop = true }
    }
    val openPrompt: (String) -> Unit = { navController.navigate("prompt/$it") { launchSingleTop = true } }
    val openProject: (String) -> Unit = { navController.navigate("project/$it") { launchSingleTop = true } }
    val openBlock: (String) -> Unit = { navController.navigate("block/$it") { launchSingleTop = true } }

    CompositionLocalProvider(LocalHasBottomBar provides showBottomBar) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = colors.surface.copy(alpha = 0.98f),
                    windowInsets = WindowInsets.safeDrawing,
                ) {
                    DrawerContent(
                        user = user,
                        projects = shellState.projects,
                        preferences = preferences,
                        selectedRoute = baseRoute,
                        onNavigate = navigate,
                        onOpenPalette = {
                            scope.launch { drawerState.close() }
                            paletteOpen = true
                        },
                        onNewProject = { navigate("projects?new=true") },
                        onUpdatePreferences = onUpdatePreferences,
                        onSignOut = onSignOut,
                    )
                }
            },
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showBottomBar) {
                        WorkspaceBottomBar(
                            currentRoute = baseRoute,
                            onNavigate = navigate,
                        )
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = "home",
                    modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                ) {
                    composable("home") {
                        HomeScreen(
                            onOpenDrawer = openDrawer,
                            onOpenPalette = { paletteOpen = true },
                            onOpenPrompt = openPrompt,
                            onOpenProject = openProject,
                            onNavigate = navigate,
                            userName = user.displayName?.trim()?.split(" ")?.firstOrNull()
                                ?: user.email?.substringBefore("@").orEmpty(),
                        )
                    }

                    composable(
                        route = "prompts?new={new}",
                        arguments = listOf(
                            navArgument("new") { type = NavType.BoolType; defaultValue = false },
                        ),
                    ) { entry ->
                        PromptsScreen(
                            autoCreate = entry.arguments?.getBoolean("new") == true,
                            onOpenDrawer = openDrawer,
                            onOpenPalette = { paletteOpen = true },
                            onOpenPrompt = openPrompt,
                            onNewProject = {
                                navController.navigate("projects?new=true") { launchSingleTop = true }
                            },
                        )
                    }

                    composable(
                        route = "prompt/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.StringType }),
                    ) { entry ->
                        PromptEditorScreen(
                            promptId = entry.arguments?.getString("id").orEmpty(),
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = "projects?new={new}",
                        arguments = listOf(
                            navArgument("new") { type = NavType.BoolType; defaultValue = false },
                        ),
                    ) { entry ->
                        ProjectsScreen(
                            autoCreate = entry.arguments?.getBoolean("new") == true,
                            onOpenDrawer = openDrawer,
                            onOpenPalette = { paletteOpen = true },
                            onOpenProject = openProject,
                        )
                    }

                    composable(
                        route = "project/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.StringType }),
                    ) { entry ->
                        ProjectDetailScreen(
                            projectId = entry.arguments?.getString("id").orEmpty(),
                            onBack = { navController.popBackStack() },
                            onOpenPrompt = openPrompt,
                        )
                    }

                    composable(
                        route = "blocks?new={new}",
                        arguments = listOf(
                            navArgument("new") { type = NavType.BoolType; defaultValue = false },
                        ),
                    ) { entry ->
                        BlocksScreen(
                            autoCreate = entry.arguments?.getBoolean("new") == true,
                            onOpenDrawer = openDrawer,
                            onOpenPalette = { paletteOpen = true },
                            onOpenBlock = openBlock,
                        )
                    }

                    composable(
                        route = "block/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.StringType }),
                    ) { entry ->
                        BlockEditorScreen(
                            blockId = entry.arguments?.getString("id").orEmpty(),
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable("favorites") {
                        FavoritesScreen(
                            onOpenDrawer = openDrawer,
                            onOpenPalette = { paletteOpen = true },
                            onOpenPrompt = openPrompt,
                            onOpenBlock = openBlock,
                        )
                    }

                    composable("settings") {
                        SettingsScreen(
                            user = user,
                            preferences = preferences,
                            syncStatus = syncStatus,
                            onUpdatePreferences = onUpdatePreferences,
                            onResetPreferences = onResetPreferences,
                            onSignOut = onSignOut,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }

        PaletteSheet(
            open = paletteOpen,
            onDismiss = { paletteOpen = false },
            projects = shellState.projects,
            prompts = shellState.prompts,
            preferences = preferences,
            onCycleTheme = {
                val next = when (preferences.theme) {
                    ThemeMode.LIGHT -> ThemeMode.DARK
                    ThemeMode.DARK -> ThemeMode.SYSTEM
                    ThemeMode.SYSTEM -> ThemeMode.LIGHT
                }
                onUpdatePreferences { it.copy(theme = next) }
            },
            onNavigate = { target ->
                paletteOpen = false
                navigate(target)
            },
            onNewPrompt = {
                paletteOpen = false
                navController.navigate("prompts?new=true") { launchSingleTop = true }
            },
            onNewProject = {
                paletteOpen = false
                navController.navigate("projects?new=true") { launchSingleTop = true }
            },
            onNewBlock = {
                paletteOpen = false
                navController.navigate("blocks?new=true") { launchSingleTop = true }
            },
        )
    }
}

@Composable
private fun WorkspaceBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
) {
    val colors = LocalLexoraColors.current
    val items = listOf(
        Triple("home", "Home", Icons.Filled.Home),
        Triple("prompts", "Prompts", Icons.Filled.Layers),
        Triple("projects", "Projects", Icons.Filled.Folder),
        Triple("blocks", "Blocks", Icons.Filled.GridView),
    )
    NavigationBar(
        containerColor = colors.surface.copy(alpha = 0.94f),
        tonalElevation = 0.dp,
    ) {
        items.forEach { (route, label, icon) ->
            NavigationBarItem(
                selected = currentRoute == route,
                onClick = { if (currentRoute != route) onNavigate(route) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.primaryForeground,
                    selectedTextColor = colors.foreground,
                    indicatorColor = colors.primary,
                    unselectedIconColor = colors.mutedForeground,
                    unselectedTextColor = colors.mutedForeground,
                ),
            )
        }
    }
}

@Composable
private fun DrawerContent(
    user: AuthUser,
    projects: List<Project>,
    preferences: Preferences,
    selectedRoute: String,
    onNavigate: (String) -> Unit,
    onOpenPalette: () -> Unit,
    onNewProject: () -> Unit,
    onUpdatePreferences: ((Preferences) -> Preferences) -> Unit,
    onSignOut: () -> Unit,
) {
    val colors = LocalLexoraColors.current
    val sortedProjects = projects
        .filter { !it.archived }
        .sortedWith(compareByDescending<Project> { it.pinned }.thenBy { it.name.lowercase() })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.md, vertical = Spacing.md),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LexoraWordmark()
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface, RoundedCornerShape(12.dp))
                .border(1.dp, colors.border.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenPalette)
                .padding(horizontal = Spacing.md, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(Spacing.sm))
            Text(
                "Search workspace",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(Spacing.md))

        DrawerItem("Home", Icons.Filled.Home, selectedRoute == "home") { onNavigate("home") }
        DrawerItem("Projects", Icons.Filled.Folder, selectedRoute == "projects") { onNavigate("projects") }
        DrawerItem("All Prompts", Icons.Filled.Layers, selectedRoute == "prompts") { onNavigate("prompts") }
        DrawerItem("Blocks", Icons.Filled.GridView, selectedRoute == "blocks") { onNavigate("blocks") }
        DrawerItem("Favorites", Icons.Filled.Star, selectedRoute == "favorites") { onNavigate("favorites") }

        Spacer(Modifier.height(Spacing.lg))
        Text(
            "PROJECTS",
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedForeground,
            modifier = Modifier.padding(start = Spacing.md, bottom = 4.dp, top = 4.dp),
            letterSpacing = 1.sp,
        )
        if (sortedProjects.isEmpty()) {
            Text(
                "No projects yet.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
                modifier = Modifier.padding(horizontal = Spacing.md, vertical = 6.dp),
            )
        } else {
            sortedProjects.forEach { project ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate("project/${project.id}") }
                        .padding(horizontal = Spacing.md, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (project.pinned) "★" else "○",
                        color = if (project.pinned) colors.warning else colors.mutedForeground.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        project.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        TextButton(onClick = onNewProject, modifier = Modifier.padding(start = Spacing.xs)) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("New Project")
        }

        Spacer(Modifier.height(Spacing.lg))
        HorizontalDivider(color = colors.border.copy(alpha = 0.7f))
        Spacer(Modifier.height(Spacing.md))

        Text(
            "THEME",
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedForeground,
            modifier = Modifier.padding(start = Spacing.md, bottom = 4.dp),
            letterSpacing = 1.sp,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ThemeMode.entries.forEach { mode ->
                val selected = preferences.theme == mode
                TextButton(
                    onClick = { onUpdatePreferences { it.copy(theme = mode) } },
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            if (selected) colors.accent else Color.Transparent,
                            RoundedCornerShape(8.dp),
                        ),
                ) {
                    Text(
                        mode.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) colors.accentForeground else colors.mutedForeground,
                    )
                }
            }
        }

        Spacer(Modifier.height(Spacing.sm))
        DrawerItem("Settings", Icons.Filled.Settings, selectedRoute == "settings") { onNavigate("settings") }

        Spacer(Modifier.height(Spacing.lg))
        HorizontalDivider(color = colors.border.copy(alpha = 0.7f))
        Spacer(Modifier.height(Spacing.sm))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(colors.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    user.initials.ifBlank { "?" },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primaryForeground,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            Column(Modifier.weight(1f)) {
                Text(
                    user.displayName ?: "Account",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    user.email ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            androidx.compose.material3.IconButton(onClick = onSignOut) {
                Icon(
                    Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sign out",
                    tint = colors.mutedForeground,
                )
            }
        }
        Spacer(Modifier.height(Spacing.md))
    }
}

@Composable
private fun DrawerItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalLexoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) colors.primary else Color.Transparent,
                RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) colors.primaryForeground else colors.mutedForeground,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(Spacing.md))
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.primaryForeground else colors.foreground,
        )
    }
}
