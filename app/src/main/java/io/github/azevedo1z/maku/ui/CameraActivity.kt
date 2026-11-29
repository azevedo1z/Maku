package io.github.azevedo1z.maku.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Display
import android.view.KeyEvent
import android.view.SurfaceView
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import io.github.azevedo1z.maku.R
import io.github.azevedo1z.maku.capture.SavedCapture
import java.util.Locale

/**
 * The app's only screen. Handles plain Android concerns: permissions, volume keys, immersive mode
 * and views. Volume up takes a photo, volume down starts and stops recording.
 */
class CameraActivity : Activity(), CameraScreenView {

    /** Captures that may need permissions first. */
    private enum class CaptureAction { PHOTO, RECORD }

    private lateinit var controller: CameraScreenController
    private lateinit var torchButton: ImageButton
    private lateinit var recordButton: ImageButton
    private lateinit var thumbnail: ImageView
    private lateinit var recordingTime: TextView
    private lateinit var message: TextView
    private var lastCapture: SavedCapture? = null
    private var cameraPermissionRequested = false

    /** Permission behind the message currently shown, if any; tapping the message asks for it again. */
    private var blockedPermission: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)
        torchButton = findViewById(R.id.torch)
        recordButton = findViewById(R.id.record)
        thumbnail = findViewById(R.id.thumbnail)
        recordingTime = findViewById(R.id.recording_time)
        message = findViewById(R.id.message)

        controller = CameraScreenController(this, currentDisplay(), this)
        findViewById<SurfaceView>(R.id.viewfinder).holder.addCallback(controller)
        findViewById<View>(R.id.photo).setOnClickListener { requestCapture(CaptureAction.PHOTO) }
        recordButton.setOnClickListener { requestCapture(CaptureAction.RECORD) }
        torchButton.setOnClickListener { controller.toggleTorch() }
        thumbnail.setOnClickListener { openLastCapture() }
        message.setOnClickListener { onMessageTapped() }
    }

    override fun onResume() {
        super.onResume()
        ImmersiveMode.apply(window)
        val cameraGranted = isGranted(Manifest.permission.CAMERA)
        controller.resume(cameraGranted)
        if (!cameraGranted && !cameraPermissionRequested) {
            cameraPermissionRequested = true
            requestPermissions(arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA)
        }
    }

    override fun onPause() {
        controller.pause()
        super.onPause()
    }

    override fun onDestroy() {
        controller.destroy()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) ImmersiveMode.apply(window)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val action = when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> CaptureAction.PHOTO
            KeyEvent.KEYCODE_VOLUME_DOWN -> CaptureAction.RECORD
            else -> return super.onKeyDown(keyCode, event)
        }
        if (event.repeatCount == 0) requestCapture(action)
        return true
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // An interrupted request comes back empty: neither granted nor denied.
        if (permissions.isEmpty()) return
        val denied = permissions.filterIndexed { index, _ -> grantResults.getOrNull(index) != PackageManager.PERMISSION_GRANTED }
        if (denied.isNotEmpty()) {
            showPermissionMessage(denied.first())
            return
        }
        when (requestCode) {
            REQUEST_CAMERA -> controller.onCameraPermissionGranted()
            REQUEST_PHOTO -> perform(CaptureAction.PHOTO)
            REQUEST_RECORD -> perform(CaptureAction.RECORD)
        }
    }

    override fun showMessage(messageRes: Int) {
        blockedPermission = null
        message.setText(messageRes)
        message.visibility = View.VISIBLE
    }

    override fun hideMessage() {
        message.visibility = View.GONE
    }

    override fun showCapture(capture: SavedCapture) {
        lastCapture = capture
        thumbnail.setImageBitmap(capture.thumbnail)
        thumbnail.visibility = View.VISIBLE
    }

    override fun showRecording(recording: Boolean) {
        recordButton.isActivated = recording
        recordingTime.visibility = if (recording) View.VISIBLE else View.GONE
        if (recording) showRecordingTime(0)
    }

    override fun showRecordingTime(elapsedSeconds: Long) {
        recordingTime.text = String.format(
            Locale.US, "%02d:%02d", elapsedSeconds / SECONDS_PER_MINUTE, elapsedSeconds % SECONDS_PER_MINUTE,
        )
    }

    override fun showTorch(available: Boolean, on: Boolean) {
        torchButton.visibility = if (available) View.VISIBLE else View.INVISIBLE
        torchButton.isActivated = on
    }

    private fun requestCapture(action: CaptureAction) {
        // Stopping a recording never needs a permission.
        val stopping = action == CaptureAction.RECORD && controller.isRecording
        val missing = if (stopping) emptyList() else permissionsFor(action).filterNot(::isGranted)
        if (missing.isEmpty()) perform(action) else requestPermissions(missing.toTypedArray(), requestCodeFor(action))
    }

    private fun perform(action: CaptureAction) = when (action) {
        CaptureAction.PHOTO -> controller.takePhoto()
        CaptureAction.RECORD -> controller.toggleRecording()
    }

    private fun permissionsFor(action: CaptureAction): List<String> = buildList {
        if (action == CaptureAction.RECORD) add(Manifest.permission.RECORD_AUDIO)
        // Android 10+ saves through MediaStore, which needs no storage permission.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }

    private fun requestCodeFor(action: CaptureAction) = when (action) {
        CaptureAction.PHOTO -> REQUEST_PHOTO
        CaptureAction.RECORD -> REQUEST_RECORD
    }

    private fun showPermissionMessage(permission: String) {
        showMessage(
            when (permission) {
                Manifest.permission.CAMERA -> R.string.camera_permission_needed
                Manifest.permission.RECORD_AUDIO -> R.string.audio_permission_needed
                else -> R.string.storage_permission_needed
            },
        )
        blockedPermission = permission
    }

    private fun onMessageTapped() {
        hideMessage()
        val permission = blockedPermission ?: return
        blockedPermission = null
        if (isGranted(permission)) return
        if (shouldShowRequestPermissionRationale(permission)) {
            val requestCode = if (permission == Manifest.permission.CAMERA) REQUEST_CAMERA else REQUEST_RETRY
            requestPermissions(arrayOf(permission), requestCode)
        } else {
            // Denied with "don't ask again": only the app settings can fix it.
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        }
    }

    private fun openLastCapture() {
        val capture = lastCapture ?: return
        val uri = capture.uri ?: return
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, capture.kind.mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            startActivity(intent)
        } catch (error: ActivityNotFoundException) {
            showMessage(R.string.error_no_viewer)
        }
    }

    private fun isGranted(permission: String) = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun currentDisplay(): Display =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            checkNotNull(display)
        } else {
            @Suppress("DEPRECATION") // Context.getDisplay only exists from API 30
            windowManager.defaultDisplay
        }

    private companion object {
        const val REQUEST_CAMERA = 1
        const val REQUEST_PHOTO = 2
        const val REQUEST_RECORD = 3

        /** Re-asked from the message; the next capture press does the actual work. */
        const val REQUEST_RETRY = 4
        const val SECONDS_PER_MINUTE = 60
    }
}
