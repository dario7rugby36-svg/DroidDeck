package com.droiddeck.launcher.input

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.view.View
import com.droiddeck.launcher.session.SessionDisplay
import com.droiddeck.launcher.session.SessionPrefs
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Draws the touch controls at foldable screen sizes into app/build/preview-renders/foldable/, so their placement on an
 * unfolded inner screen and on the cover screen can be looked at without a device.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FoldableControlsRenderTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before fun reset() {
        for (name in listOf("input-profiles", "input-surfaces", "controller", "session")) {
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test @Config(qualifiers = "w750dp-h832dp-port-420dpi")
    fun innerPortraitDeck() = overlay("inner-portrait-deck", SessionPrefs.CONTROLLER_DECK)

    @Test @Config(qualifiers = "w750dp-h832dp-port-420dpi")
    fun innerPortraitXbox() = overlay("inner-portrait-xbox", SessionPrefs.CONTROLLER_XBOX360)

    @Test @Config(qualifiers = "w832dp-h750dp-land-420dpi")
    fun innerLandscapeDeck() = overlay("inner-landscape-deck", SessionPrefs.CONTROLLER_DECK)

    @Test @Config(qualifiers = "w411dp-h960dp-port-420dpi")
    fun coverPortraitDeck() = overlay("cover-portrait-deck", SessionPrefs.CONTROLLER_DECK)

    @Test @Config(qualifiers = "w832dp-h750dp-land-420dpi")
    fun innerLandscapeBelowGameDeck() = belowGame("inner-landscape-below-game-deck", SessionPrefs.CONTROLLER_DECK)

    @Test @Config(qualifiers = "w750dp-h832dp-port-420dpi")
    fun innerPortraitBelowGameXbox() = belowGame("inner-portrait-below-game-xbox", SessionPrefs.CONTROLLER_XBOX360)

    private fun gamepad() = InputLibraries.read(context).layouts.first { it.id == InputLibraries.OVERLAY }

    private fun screen() = context.resources.displayMetrics.let { it.widthPixels to it.heightPixels }

    private fun overlay(name: String, kit: String) {
        SessionPrefs.setSteamController(context, kit)
        val (w, h) = screen()
        val image = background(w, h)
        val canvas = Canvas(image)
        outline(canvas, w, w * 9 / 16, "16:9")
        draw(canvas, OnScreenControls(context, null).apply { updateLayout(gamepad()) }, w, h, 0)
        save(name, image)
    }

    private fun belowGame(name: String, kit: String) {
        SessionPrefs.setSteamController(context, kit)
        val (w, h) = screen()
        val game = SessionDisplay.unfoldedGameHeight(w, h)
        val image = background(w, h)
        val canvas = Canvas(image)
        canvas.drawRect(0f, 0f, w.toFloat(), game.toFloat(), Paint().apply { color = 0xff2a3340.toInt() })
        label(canvas, w / 2f, game / 2f, "game ${w}x$game")
        val dock = if (kit == SessionPrefs.CONTROLLER_DECK) OnScreenLayout.Dock.deck(false, null) else OnScreenLayout.Dock(false, false)
        draw(canvas, OnScreenControls(context, null, dock).apply { updateLayout(gamepad()) }, w, h - game, game)
        save(name, image)
    }

    private fun background(w: Int, h: Int) = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { eraseColor(0xff101418.toInt()) }

    private fun outline(canvas: Canvas, w: Int, h: Int, text: String) {
        val inset = 2f * context.resources.displayMetrics.density
        canvas.drawRect(inset, inset, w - inset, h - inset, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = inset
            color = 0xff5a6b80.toInt()
            pathEffect = DashPathEffect(floatArrayOf(6 * inset, 4 * inset), 0f)
        })
        label(canvas, w / 2f, h / 2f, text)
    }

    private fun label(canvas: Canvas, x: Float, y: Float, text: String) {
        canvas.drawText(text, x, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xff8fa3b8.toInt()
            textAlign = Paint.Align.CENTER
            textSize = 18f * context.resources.displayMetrics.density
        })
    }

    private fun draw(canvas: Canvas, view: View, w: Int, h: Int, top: Int) {
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        val pixels = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(pixels))
        val sample = IntArray(w * h).also { pixels.getPixels(it, 0, w, 0, 0, w, h) }
        assertTrue("the controls drew nothing", sample.any { it != 0 })
        canvas.drawBitmap(pixels, 0f, top.toFloat(), null)
        pixels.recycle()
    }

    private fun save(name: String, image: Bitmap) {
        val out = File("build/preview-renders/foldable/$name.png")
        out.parentFile?.mkdirs()
        out.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }
}
