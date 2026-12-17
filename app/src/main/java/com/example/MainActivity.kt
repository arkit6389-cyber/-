package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.remote.CharacterRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.StartScreen
import com.example.ui.theme.AetheriaTheme
import com.example.viewmodel.GameEngineViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveFullscreen()
        setContent {
            AetheriaTheme {
                AetheriaRootApp()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBarsImmersive()
        }
    }

    private fun configureImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        hideSystemBarsImmersive()
    }

    private fun hideSystemBarsImmersive() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
fun AetheriaRootApp(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedAetheriaFlow(
                currentUserId = uid,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedAetheriaFlow(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GameEngineViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GameEngineViewModel(CharacterRepository(db), currentUserId)
            }
        }
    )

    val saveState by viewModel.savedHeroState.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val worldState by viewModel.world.collectAsStateWithLifecycle()
    val rouletteState by viewModel.roulette.collectAsStateWithLifecycle()
    var showRatesModal by remember { mutableStateOf(false) }

    if (!session.inWorld) {
        StartScreen(
            userEmail = userEmail,
            saveState = saveState,
            rouletteState = rouletteState,
            showRatesModal = showRatesModal,
            onStartNew = { name, raceId -> viewModel.startNewCharacterRoll(name, raceId) },
            onContinue = { saved -> viewModel.continueSavedHero(saved) },
            onOpenRates = { showRatesModal = true },
            onCloseRates = { showRatesModal = false },
            onSkipRoulette = { viewModel.skipRoulette() },
            onCancelRoulette = { viewModel.cancelRoulette() },
            onConfirmEnterWorld = { viewModel.confirmRouletteAndEnterWorld() },
            onSignOut = {
                signOutUser(credentialManager, scope)
            }
        )
    } else {
        GameScreen(
            session = session,
            worldState = worldState,
            onJoystickMove = { vx, vy -> viewModel.setJoystickVector(vx, vy) },
            onRotateCamera = { delta -> viewModel.rotateCamera(delta) },
            onCycleCameraPreset = { viewModel.cycleCameraPreset() },
            onAttack = { viewModel.doAttack() },
            onSkill = { idx -> viewModel.doSkill(idx) },
            onDodge = { viewModel.doDodge() },
            onUsePotion = { viewModel.usePotion() },
            onTalkNpc = { viewModel.interactWithNearNpc() },
            onOpenModal = { modal -> viewModel.openModal(modal) },
            onCloseModal = { viewModel.closeModal() },
            onWarpTown = { viewModel.warpToZone("town") },
            onExitToTitle = { viewModel.exitToTitle() },
            onAddStat = { key, amt -> viewModel.addStatPoint(key, amt) },
            onResetStats = { viewModel.resetStats() },
            onEquipWeapon = { id -> viewModel.equipWeapon(id) },
            onSelectAtlasZone = { id -> viewModel.selectAtlasZone(id) },
            onWarpZone = { id -> viewModel.warpToZone(id) },
            onChoosePrimaryClass = { id -> viewModel.choosePrimaryClass(id) },
            onChooseSecondaryClass = { id -> viewModel.chooseSecondaryClass(id) },
            onBuyShop = { type, cost -> viewModel.buyFromShop(type, cost) }
        )
    }
}
