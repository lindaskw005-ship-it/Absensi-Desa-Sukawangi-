package com.example

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.LocationHelper
import com.example.data.SukawangiRepository
import com.example.data.UiState
import com.example.ui.MainViewModel
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AttendanceHomeScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.AbsensiSukawangiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ABSENSI("absensi", R.string.nav_absensi, Icons.Filled.GpsFixed, Icons.Outlined.GpsFixed),
    RIWAYAT("riwayat", R.string.nav_riwayat, Icons.Filled.History, Icons.Outlined.History),
    ADMIN("admin", R.string.nav_admin, Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings),
    PROFIL("profil", R.string.nav_profil, Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AbsensiSukawangiTheme {
                AbsensiSukawangiRoot()
            }
        }
    }
}

@Composable
private fun AbsensiSukawangiRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedApp(
                currentUserId = user.uid,
                userEmail = user.email
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedApp(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val vm: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    currentUserId = currentUserId,
                    repository = SukawangiRepository(context.applicationContext)
                )
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val officeConfig by vm.officeConfigState.collectAsStateWithLifecycle()
    val myAttendanceState by vm.myAttendanceState.collectAsStateWithLifecycle()
    val adminAttendanceState by vm.adminAttendanceState.collectAsStateWithLifecycle()
    val adminInvites by vm.adminInvitesState.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val selectedAdminDate by vm.selectedAdminDate.collectAsStateWithLifecycle()
    val gpsReading by vm.gpsReading.collectAsStateWithLifecycle()
    val isFetchingGps by vm.isFetchingGps.collectAsStateWithLifecycle()
    val gpsError by vm.gpsError.collectAsStateWithLifecycle()
    val isSubmitting by vm.isSubmitting.collectAsStateWithLifecycle()

    var hasLocationPermission by remember {
        mutableStateOf(LocationHelper.hasLocationPermission(context))
    }
    var currentTab by rememberSaveable { mutableStateOf(AppTab.ABSENSI) }
    var editingEmployeeProfile by rememberSaveable { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            vm.refreshLocation(context)
        }
    }

    LaunchedEffect(Unit) {
        vm.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            vm.refreshLocation(context)
        }
    }

    // Back from secondary tabs to Absensi home tab
    if (currentTab != AppTab.ABSENSI && !editingEmployeeProfile) {
        BackHandler { currentTab = AppTab.ABSENSI }
    }

    when (val pState = profileState) {
        UiState.Loading -> {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
        is UiState.Error -> {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pState.message,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null || editingEmployeeProfile) {
                OnboardingProfileScreen(
                    currentEmployeeId = profile?.employeeId,
                    isSubmitting = isSubmitting,
                    allowBack = profile != null,
                    onCancel = { editingEmployeeProfile = false },
                    onSelectEmployee = { employee ->
                        vm.saveEmployeeProfile(employee, profile) {
                            editingEmployeeProfile = false
                        }
                    }
                )
            } else {
                val tabs = remember(isAdmin) {
                    if (isAdmin) listOf(AppTab.ABSENSI, AppTab.RIWAYAT, AppTab.ADMIN, AppTab.PROFIL)
                    else listOf(AppTab.ABSENSI, AppTab.RIWAYAT, AppTab.PROFIL)
                }
                if (currentTab !in tabs) currentTab = AppTab.ABSENSI

                val todayStr = remember { SukawangiRepository.todayDateString() }
                val todayRecord = (myAttendanceState as? UiState.Success)?.data
                    ?.firstOrNull { it.date == todayStr }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            )
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar {
                                    tabs.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            modifier = Modifier.testTag("nav_${tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail {
                                    tabs.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            modifier = Modifier.testTag("nav_${tab.route}")
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                when (currentTab) {
                                    AppTab.ABSENSI -> AttendanceHomeScreen(
                                        profile = profile,
                                        officeConfig = officeConfig,
                                        todayRecord = todayRecord,
                                        gpsReading = gpsReading,
                                        isFetchingGps = isFetchingGps,
                                        gpsError = gpsError,
                                        hasLocationPermission = hasLocationPermission,
                                        isSubmitting = isSubmitting,
                                        onRequestLocationPermission = {
                                            locationLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        },
                                        onRefreshGps = { vm.refreshLocation(context) },
                                        onCheckIn = { notes -> vm.performCheckIn(profile, notes) },
                                        onCheckOut = { recId, notes -> vm.performCheckOut(recId, notes) },
                                        onSubmitLeave = { status, reason, onDone ->
                                            vm.submitLeave(profile, status, reason, onDone)
                                        }
                                    )
                                    AppTab.RIWAYAT -> HistoryScreen(
                                        attendanceState = myAttendanceState
                                    )
                                    AppTab.ADMIN -> AdminPanelScreen(
                                        selectedDate = selectedAdminDate,
                                        officeConfig = officeConfig,
                                        gpsReading = gpsReading,
                                        attendanceState = adminAttendanceState,
                                        adminInvites = adminInvites,
                                        isSubmitting = isSubmitting,
                                        onShiftDate = { vm.shiftAdminDate(it) },
                                        onResetToday = { vm.setAdminDate(SukawangiRepository.todayDateString()) },
                                        onVerifyToggle = { rec, verified -> vm.adminVerifyRecord(rec, verified) },
                                        onUpdateRecord = { id, status, notes, verified, done ->
                                            vm.adminUpdateRecord(id, status, notes, verified, done)
                                        },
                                        onDeleteRecord = { id -> vm.adminDeleteRecord(id) },
                                        onSaveOfficeConfig = { cfg, done -> vm.saveOfficeConfig(cfg, done) },
                                        onAddAdminInvite = { email, note, done -> vm.addAdminInvite(email, note, done) },
                                        onRemoveAdminInvite = { email -> vm.removeAdminInvite(email) }
                                    )
                                    AppTab.PROFIL -> ProfileScreen(
                                        profile = profile,
                                        userEmail = userEmail,
                                        isAdmin = isAdmin,
                                        officeConfig = officeConfig,
                                        onEditEmployee = { editingEmployeeProfile = true },
                                        onSignOut = {
                                            signOutUser(
                                                credentialManager = credentialManager,
                                                scope = scope
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
