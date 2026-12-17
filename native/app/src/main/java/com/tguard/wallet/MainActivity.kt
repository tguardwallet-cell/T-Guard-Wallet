package com.tguard.wallet

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.fragment.app.FragmentActivity
import com.tguard.wallet.ui.*

class MainActivity : FragmentActivity() {
    private lateinit var model: AppModel
    private var leftAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!BuildConfig.ALLOW_SCREENSHOTS) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        // dark app: light (white) status/navigation bar icons
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        I18n.init(this)
        model = AppModel(this)
        TGMessagingService.ensureChannel(this)
        setContent {
            // screens that show secrets are never capturable, even in the preview build
            // key screens: always blocked; elsewhere the user's "block screenshots" setting decides
            val secret = model.route in setOf(Route.ShowWords, Route.VerifyWords, Route.ShowKey, Route.Import, Route.BackupAuth, Route.Adding)
            androidx.compose.runtime.LaunchedEffect(secret, model.blockScreens) {
                if (secret || model.blockScreens) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            TGTheme {
                CompositionLocalProvider(LocalLayoutDirection provides if (I18n.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    when (model.route) {
                        Route.Welcome -> WelcomeScreen(model)
                        Route.ShowWords -> ShowWordsScreen(model)
                        Route.VerifyWords -> VerifyWordsScreen(model)
                        Route.Import -> ImportScreen(model)
                        Route.SetPin -> SetPinScreen(model)
                        Route.Unlock -> UnlockScreen(model)
                        Route.PinForBio -> PinForBioScreen(model)
                        Route.Home -> HomeScreen(model)
                        Route.Receive -> ReceiveScreen(model)
                        Route.Send -> SendScreen(model)
                        Route.Review -> ReviewScreen(model)
                        Route.AuthSend -> AuthSendScreen(model)
                        Route.Result -> ResultScreen(model)
                        Route.Adding -> AddingScreen(model)
                        Route.ChangePin -> ChangePinScreen(model)
                        Route.BackupAuth -> BackupAuthScreen(model)
                        Route.ShowKey -> ShowKeyScreen(model)
                        Route.Privacy -> PrivacyScreen(model)
                        Route.Tokens -> TokensScreen(model)
                        Route.Swap -> SwapScreen(model)
                        Route.SwapReview -> SwapReviewScreen(model)
                        Route.Help -> HelpScreen(model)
                    }
                }
            }
        }
    }

    override fun onStop() { super.onStop(); leftAt = SystemClock.elapsedRealtime() }

    // auto-lock: back after longer than the chosen time => PIN / fingerprint again
    override fun onStart() {
        super.onStart()
        if (leftAt > 0 && model.vault.isOpen && SystemClock.elapsedRealtime() - leftAt > model.autoLockMs) model.lock()
        leftAt = 0
    }

}
