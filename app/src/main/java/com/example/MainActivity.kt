package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.Coil
import coil.ImageLoader
import com.example.engine.OpenMediaHubClient
import com.example.engine.configureAppCheck
import com.example.model.FontLibrary
import com.example.ui.components.KadrIntroSplash
import com.example.ui.screens.AiDirectorScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.state.AppRoute
import com.example.ui.state.EditorViewModel
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaCyanContainer
import com.example.ui.theme.KadrTheme
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Coil.setImageLoader(
            ImageLoader.Builder(applicationContext)
                .okHttpClient(OpenMediaHubClient.client)
                .crossfade(true)
                .build()
        )
        FontLibrary.loadSavedFonts(applicationContext)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            KadrTheme {
                KadrStudioApp()
            }
        }
    }
}

@Composable
fun KadrStudioApp(viewModel: EditorViewModel = viewModel()) {
    val route by viewModel.route.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val studioSettings by viewModel.studioSettings.collectAsStateWithLifecycle()
    val jarvisModels by viewModel.jarvisModels.collectAsStateWithLifecycle()
    val isTestingJarvis by viewModel.isTestingJarvis.collectAsStateWithLifecycle()
    val jarvisTestStatus by viewModel.jarvisTestStatus.collectAsStateWithLifecycle()
    val activePreviewId by viewModel.activePreviewId.collectAsStateWithLifecycle()
    val requestedHubTab by viewModel.requestedHubTab.collectAsStateWithLifecycle()
    val aiDirectorState by viewModel.aiDirectorState.collectAsStateWithLifecycle()
    val aiExtractedFrames by viewModel.aiExtractedFrames.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showIntro by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    Box(modifier = Modifier.fillMaxSize()) {
    if (route is AppRoute.Editor) {
        Box(modifier = Modifier.fillMaxSize()) {
            EditorScreen(
                viewModel = viewModel,
                onBack = { viewModel.navigateTo(AppRoute.Home) }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.TopCenter)
                    .padding(top = 56.dp)
            )
        }
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = StudioBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = StudioSurface,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CinemaCyan,
                        selectedTextColor = CinemaCyan,
                        indicatorColor = CinemaCyanContainer,
                        unselectedIconColor = StudioTextMuted,
                        unselectedTextColor = StudioTextMuted
                    )
                    NavigationBarItem(
                        selected = route is AppRoute.Home,
                        onClick = { viewModel.navigateTo(AppRoute.Home) },
                        icon = {
                            Icon(
                                if (route is AppRoute.Home) Icons.Rounded.MovieCreation else Icons.Outlined.MovieCreation,
                                contentDescription = "المشاريع"
                            )
                        },
                        label = { Text("المشاريع") },
                        colors = navColors,
                        modifier = Modifier.testTag("nav_home")
                    )
                    NavigationBarItem(
                        selected = route is AppRoute.AiDirector,
                        onClick = { viewModel.navigateTo(AppRoute.AiDirector) },
                        icon = {
                            Icon(
                                if (route is AppRoute.AiDirector) Icons.Rounded.AutoFixHigh else Icons.Outlined.AutoFixHigh,
                                contentDescription = "المخرج الذكي"
                            )
                        },
                        label = { Text("الذكي") },
                        colors = navColors,
                        modifier = Modifier.testTag("nav_ai_director")
                    )
                    NavigationBarItem(
                        selected = route is AppRoute.Templates,
                        onClick = { viewModel.navigateTo(AppRoute.Templates) },
                        icon = {
                            Icon(
                                if (route is AppRoute.Templates) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                                contentDescription = "المكتبة"
                            )
                        },
                        label = { Text("المكتبة") },
                        colors = navColors,
                        modifier = Modifier.testTag("nav_templates")
                    )
                    NavigationBarItem(
                        selected = route is AppRoute.Settings,
                        onClick = { viewModel.navigateTo(AppRoute.Settings) },
                        icon = {
                            Icon(
                                if (route is AppRoute.Settings) Icons.Rounded.Settings else Icons.Outlined.Settings,
                                contentDescription = "الإعدادات"
                            )
                        },
                        label = { Text("الإعدادات") },
                        colors = navColors,
                        modifier = Modifier.testTag("nav_settings")
                    )
                }
            }
        ) { innerPadding ->
            when (route) {
                is AppRoute.Home -> HomeScreen(
                    projects = projects,
                    onCreateFromMedia = { uris, ratio -> viewModel.createProjectFromUris(uris, ratio) },
                    onCreateBlank = { ratio -> viewModel.createNewBlankProject(ratio) },
                    onOpenTemplate = { tpl -> viewModel.createProjectFromTemplate(tpl) },
                    onOpenProject = { id -> viewModel.openProject(id) },
                    onDuplicateProject = { id -> viewModel.duplicateProject(id) },
                    onDeleteProject = { id -> viewModel.deleteProject(id) },
                    onOpenAiDirector = { viewModel.navigateTo(AppRoute.AiDirector) },
                    onOpenHubTab = { tabIdx -> viewModel.openHubAtTab(tabIdx) },
                    modifier = Modifier.padding(innerPadding)
                )
                is AppRoute.AiDirector -> AiDirectorScreen(
                    aiState = aiDirectorState,
                    extractedFrames = aiExtractedFrames,
                    onGenerateMontage = { uris, sceneKeys, audioUri, options ->
                        viewModel.runAiMontage(uris, sceneKeys, audioUri, options)
                    },
                    onOpenGeneratedProject = { projectId -> viewModel.openProject(projectId) },
                    onResetState = { viewModel.resetAiDirectorState() },
                    modifier = Modifier.padding(innerPadding)
                )
                is AppRoute.Templates -> TemplatesScreen(
                    activePreviewId = activePreviewId,
                    initialTab = requestedHubTab,
                    onTabSelected = { tabIdx -> viewModel.setRequestedHubTab(tabIdx) },
                    onUseTemplate = { tpl -> viewModel.createProjectFromTemplate(tpl) },
                    onUseDownloadedImage = { file, title -> viewModel.addDownloadedImageToStudio(file, title) },
                    onPreviewLocalAudio = { id, key -> viewModel.previewLocalSfxKey(id, key) },
                    onPreviewRemoteAudio = { id, url -> viewModel.previewRemoteAudioUrl(id, url) },
                    onStopAudioPreview = { viewModel.stopAudioPreview() },
                    onAddLocalSfx = { sfx -> viewModel.addLocalSfxFromHub(sfx) },
                    onUseDownloadedAudio = { file, title, durMs -> viewModel.addDownloadedAudioToStudio(file, title, durMs) },
                    onImportDeviceAudio = { uri -> viewModel.importDeviceAudioToStudio(uri) },
                    onAddSticker = { spec -> viewModel.addStickerFromHub(spec) },
                    onApplyVfxToStudio = { effect -> viewModel.applyVfxFromHub(effect) },
                    onFontReady = { font -> viewModel.showToast("تم تجهيز الخط: ${font.displayName} داخل المحرر") },
                    modifier = Modifier.padding(innerPadding)
                )
                is AppRoute.Settings -> SettingsScreen(
                    settings = studioSettings,
                    jarvisModels = jarvisModels,
                    isTestingJarvis = isTestingJarvis,
                    jarvisTestStatus = jarvisTestStatus,
                    onUseJarvisAiChange = { viewModel.setUseJarvisAi(it) },
                    onJarvisModelChange = { viewModel.setJarvisModelId(it) },
                    onTestJarvisConnection = { viewModel.testJarvisConnection() },
                    onResolutionChange = { viewModel.setDefaultResolution(it) },
                    onFpsChange = { viewModel.setDefaultFps(it) },
                    onSnapChange = { viewModel.setSnapEnabled(it) },
                    onHapticsChange = { viewModel.setHapticsEnabled(it) },
                    onAutoSaveChange = { viewModel.setAutoSaveEnabled(it) },
                    onGridChange = { viewModel.setDefaultGrid(it) },
                    onClearCache = { viewModel.clearExportCache() },
                    modifier = Modifier.padding(innerPadding)
                )
                is AppRoute.Editor -> Unit
            }
        }
    }
    if (showIntro) {
        KadrIntroSplash(onFinished = { showIntro = false })
    }
    }
}
