package io.github.shweepsi.heystream

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.shweepsi.heystream.data.Telemetry
import io.github.shweepsi.heystream.data.TelemetryWorker
import io.github.shweepsi.heystream.ui.LocalAppGraph
import io.github.shweepsi.heystream.ui.graph
import io.github.shweepsi.heystream.ui.nav.AppNavigation
import io.github.shweepsi.heystream.ui.update.UpdatePrompt
import io.github.shweepsi.heystream.ui.theme.HeyStreamTheme
import io.github.shweepsi.heystream.ui.theme.isPhone

class MainActivity : AppCompatActivity() {
    private val app get() = application as HeyStreamApp

    override fun onCreate(savedInstanceState: Bundle?) {
        // Toujours sombre : icônes claires des barres système, même si le
        // téléphone est en thème clair.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        app.session.ensureStarted()
        val graph = app.graph()
        setContent {
            CompositionLocalProvider(LocalAppGraph provides graph) {
                HeyStreamTheme {
                    AppNavigation()
                    UpdatePrompt(app.updater)
                }
            }
        }
        hideSystemBarsOnPhone()
    }

    /**
     * Le système remontre les barres après un dialogue, le clavier, un
     * glissement ou un retour dans l'app : on les masque à nouveau dès que la
     * fenêtre reprend le focus.
     */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBarsOnPhone()
    }

    /**
     * Téléphone : plein écran, barres système masquées (un glissement depuis
     * le bord les rappelle un moment). Décidé le 2026-12-08 : la barre d'état
     * et les boutons de navigation prenaient trop de place. Rien sur tablette
     * ni sur TV.
     */
    private fun hideSystemBarsOnPhone() {
        if (!isPhone()) return
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onStart() {
        super.onStart()
        app.player.onForeground()
        app.updater.onForeground()
        Telemetry.event("foreground")
    }

    /**
     * En arrière-plan, le flux est fermé (l'abonnement n'a souvent qu'une
     * connexion) et les catégories adultes sont reverrouillées. Pas lors d'une
     * simple recréation (changement de langue).
     *
     * Le reverrouillage se termine hors du fil principal : le flux est retenu
     * jusqu'à ce que son écran, une fois le verrou posé, ait vérifié qu'il
     * reste visible. Un retour rapide ne rouvre donc rien d'adulte.
     */
    override fun onStop() {
        Telemetry.event("background")
        Telemetry.memory("background")
        TelemetryWorker.soon(this)
        app.player.onBackground()
        if (!isChangingConfigurations) {
            app.session.lockParental()
            app.player.hold()
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing) app.player.stop()
        super.onDestroy()
    }
}
