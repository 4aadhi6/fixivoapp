package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.awaitCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.UiState
import com.example.data.ADMIN_BOOTSTRAP_EMAIL
import com.example.data.AiDocumentVerifier
import com.example.data.FixivoRepository
import com.example.data.FixivoWorkflowRepository
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.signOutFromFirebase
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FixivoBrandBadge
import com.example.ui.components.FixivoWordmark
import androidx.compose.ui.unit.sp
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.AdminWorkflowViewModel
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.CustomerViewModel
import com.example.viewmodel.CustomerWorkflowViewModel
import com.example.viewmodel.TechnicianViewModel
import com.example.viewmodel.WorkerWorkflowViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private enum class PortalDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CUSTOMER("Services", Icons.Filled.Devices, Icons.Outlined.Devices),
    TECHNICIAN("Expert", Icons.Filled.Build, Icons.Outlined.Build),
    ADMIN("Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
}

@Composable
fun FixivoApp() {
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf<com.google.firebase.auth.FirebaseUser?>(null) }

    // Defer FirebaseAuth lookup/listener until after the initial splash frame commits
    // so the main thread does not stall the WindowManager SurfaceSyncGroup transaction.
    LaunchedEffect(Unit) {
        withFrameNanos { }
        val auth = Firebase.auth
        currentUser = auth.currentUser
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        try {
            awaitCancellation()
        } finally {
            auth.removeAuthStateListener(listener)
        }
    }

    val rootState = when {
        showSplash -> "splash"
        currentUser == null -> "auth"
        else -> "app_${currentUser!!.uid}"
    }

    Crossfade(
        targetState = rootState,
        animationSpec = tween(durationMillis = 260),
        label = "rootTransition"
    ) { state ->
        when {
            state == "splash" -> SplashScreen(onFinished = { showSplash = false })
            state == "auth" -> AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
            else -> {
                val uid = currentUser?.uid.orEmpty()
                if (uid.isNotBlank()) {
                    key(uid) {
                        AuthenticatedFixivoShell(
                            uid = uid,
                            userEmail = currentUser?.email,
                            displayName = currentUser?.displayName ?: currentUser?.email?.substringBefore("@") ?: "User",
                            isAdminEmail = currentUser?.isEmailVerified == true &&
                                currentUser?.email.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedFixivoShell(
    uid: String,
    userEmail: String?,
    displayName: String,
    isAdminEmail: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val repository = remember(context) { FixivoRepository(context.applicationContext) }
    val workflowRepository = remember(context) { FixivoWorkflowRepository(context.applicationContext) }
    val aiVerifier = remember { AiDocumentVerifier() }

    val authVm: AuthViewModel = viewModel(
        key = "auth_$uid",
        factory = viewModelFactory {
            initializer { AuthViewModel(repository, uid) }
        }
    )

    val staffMembership by remember(repository, userEmail) {
        repository.observeMyStaffMembership(userEmail)
    }.collectAsStateWithLifecycle(initialValue = null)
    val isDelegatedStaff = staffMembership?.active == true
    val hasAdminAccess = isAdminEmail || isDelegatedStaff

    val profileState by authVm.profileState.collectAsStateWithLifecycle()
    val isSavingRole by authVm.isSavingRole.collectAsStateWithLifecycle()
    val actionError by authVm.actionError.collectAsStateWithLifecycle()

    when (val state = profileState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is UiState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ErrorBanner(message = state.message)
                Spacer(Modifier.size(16.dp))
                IconButton(onClick = { signOutFromFirebase(credentialManager, scope) }) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out")
                }
            }
        }

        is UiState.Success -> {
            val profile = state.data
            if (profile == null) {
                RoleOnboardingScreen(
                    displayName = displayName,
                    isAdminEmail = isAdminEmail,
                    isSaving = isSavingRole,
                    errorMessage = actionError,
                    onDismissError = { authVm.clearError() },
                    onConfirmRole = { role, specialty -> authVm.completeOnboarding(role, specialty) }
                )
            } else {
                val allowedTabs = remember(profile.parsedRole, hasAdminAccess) {
                    when {
                        profile.parsedRole == UserRole.ADMIN || hasAdminAccess -> PortalDestination.entries
                        profile.parsedRole == UserRole.TECHNICIAN -> listOf(PortalDestination.TECHNICIAN, PortalDestination.CUSTOMER)
                        else -> listOf(PortalDestination.CUSTOMER, PortalDestination.TECHNICIAN)
                    }
                }
                var activePortal by remember(uid) {
                    mutableStateOf(
                        when {
                            profile.parsedRole == UserRole.ADMIN || hasAdminAccess -> PortalDestination.ADMIN
                            profile.parsedRole == UserRole.TECHNICIAN -> PortalDestination.TECHNICIAN
                            else -> PortalDestination.CUSTOMER
                        }
                    )
                }
                var showBookingTrigger by remember { mutableIntStateOf(0) }

                val customerVm: CustomerViewModel = viewModel(
                    key = "cust_$uid",
                    factory = viewModelFactory { initializer { CustomerViewModel(repository, uid) } }
                )
                val customerWorkflowVm: CustomerWorkflowViewModel = viewModel(
                    key = "cust_wf_$uid",
                    factory = viewModelFactory { initializer { CustomerWorkflowViewModel(workflowRepository, uid) } }
                )
                val technicianVm: TechnicianViewModel = viewModel(
                    key = "tech_$uid",
                    factory = viewModelFactory { initializer { TechnicianViewModel(repository, aiVerifier, uid) } }
                )
                val workerWorkflowVm: WorkerWorkflowViewModel = viewModel(
                    key = "tech_wf_$uid",
                    factory = viewModelFactory {
                        initializer { WorkerWorkflowViewModel(repository, workflowRepository, aiVerifier, uid) }
                    }
                )
                val showMessage: (String) -> Unit = remember {
                    { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            TopAppBar(
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                title = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        FixivoBrandBadge(size = 36.dp)
                                        Column {
                                            FixivoWordmark(fontSize = 20.sp)
                                            Text(
                                                when {
                                                    isAdminEmail -> "Master Admin"
                                                    isDelegatedStaff -> staffMembership?.parsedRole?.label ?: "Staff Admin"
                                                    else -> "${profile.parsedRole.label} Portal"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = { signOutFromFirebase(credentialManager, scope) },
                                        modifier = Modifier.testTag("sign_out_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Logout,
                                            contentDescription = "Sign out"
                                        )
                                    }
                                }
                            )
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = androidx.compose.ui.graphics.Color.White,
                                    tonalElevation = 2.dp
                                ) {
                                    allowedTabs.forEach { dest ->
                                        val selected = activePortal == dest
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { activePortal = dest },
                                            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                                selectedIconColor = com.example.ui.theme.FixivoCharcoal,
                                                selectedTextColor = com.example.ui.theme.FixivoCharcoal,
                                                indicatorColor = com.example.ui.theme.FixivoGoldContainer,
                                                unselectedIconColor = com.example.ui.theme.SlateMutedLight,
                                                unselectedTextColor = com.example.ui.theme.SlateMutedLight
                                            ),
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = { Text(dest.label) }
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
                                NavigationRail(
                                    containerColor = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    allowedTabs.forEach { dest ->
                                        val selected = activePortal == dest
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { activePortal = dest },
                                            colors = androidx.compose.material3.NavigationRailItemDefaults.colors(
                                                selectedIconColor = com.example.ui.theme.FixivoCharcoal,
                                                selectedTextColor = com.example.ui.theme.FixivoCharcoal,
                                                indicatorColor = com.example.ui.theme.FixivoGoldContainer
                                            ),
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = { Text(dest.label) }
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                when (activePortal) {
                                    PortalDestination.CUSTOMER -> CustomerPortalScreen(
                                        profile = profile,
                                        viewModel = customerVm,
                                        workflowVm = customerWorkflowVm,
                                        showBookingTrigger = showBookingTrigger,
                                        onMessageShown = showMessage
                                    )

                                    PortalDestination.TECHNICIAN -> {
                                        TechnicianPortalScreen(
                                            profile = profile,
                                            viewModel = technicianVm,
                                            workerWorkflowVm = workerWorkflowVm,
                                            onMessageShown = showMessage
                                        )
                                    }

                                    PortalDestination.ADMIN -> {
                                        val adminVm: AdminViewModel = viewModel(
                                            key = "admin_$uid",
                                            factory = viewModelFactory { initializer { AdminViewModel(repository) } }
                                        )
                                        val adminWorkflowVm: AdminWorkflowViewModel = viewModel(
                                            key = "admin_wf_$uid",
                                            factory = viewModelFactory { initializer { AdminWorkflowViewModel(workflowRepository) } }
                                        )
                                        AdminDashboardScreen(
                                            isMasterAdmin = isAdminEmail,
                                            viewModel = adminVm,
                                            workflowVm = adminWorkflowVm,
                                            onMessageShown = showMessage
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}
