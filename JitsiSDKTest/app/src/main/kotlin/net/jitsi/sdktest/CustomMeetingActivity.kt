package net.jitsi.sdktest

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.facebook.react.modules.core.PermissionListener
import org.jitsi.meet.sdk.BroadcastEvent
import org.jitsi.meet.sdk.BroadcastIntentHelper
import org.jitsi.meet.sdk.JitsiMeet
import org.jitsi.meet.sdk.JitsiMeetActivityDelegate
import org.jitsi.meet.sdk.JitsiMeetActivityInterface
import org.jitsi.meet.sdk.JitsiMeetConferenceOptions
import org.jitsi.meet.sdk.JitsiMeetView
import timber.log.Timber
import java.net.MalformedURLException
import java.net.URL

class CustomMeetingActivity : AppCompatActivity(), JitsiMeetActivityInterface {

    private lateinit var jitsiView: JitsiMeetView

    private val broadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            intent?.let {
                val event = BroadcastEvent(it)
                Timber.d("Jitsi event: ${event.type}")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_custom_meeting)

        // Default options
        val serverURL: URL = try {
            URL("https://meet.donetech.ir")
        } catch (e: MalformedURLException) {
            throw RuntimeException("Invalid server URL!", e)
        }

        val defaultOptions = JitsiMeetConferenceOptions.Builder()
            .setServerURL(serverURL)
            .setFeatureFlag("welcomepage.enabled", false)
            .setFeatureFlag("filmstrip.enabled", true)
            .setFeatureFlag("toolbox.enabled", true)
            .setFeatureFlag("pip.enabled", true)
            // Ensure we start with media on
            .setConfigOverride("startWithAudioMuted", false)
            .setConfigOverride("startWithVideoMuted", false)
            .build()
        JitsiMeet.setDefaultConferenceOptions(defaultOptions)

        // Create and attach view
        jitsiView = JitsiMeetView(this)
        findViewById<FrameLayout>(R.id.jitsiContainer).addView(jitsiView)

        // Join room
        val room = intent.getStringExtra("ROOM") ?: "test-room"
        val opts = JitsiMeetConferenceOptions.Builder()
            .setRoom(room)
            .setAudioMuted(false)
            .setVideoMuted(false)
            .build()
        jitsiView.join(opts)

        registerForBroadcasts()

        // Sample: hangup button behavior if present in layout
        findViewById<android.view.View>(R.id.btnHangup)?.setOnClickListener {
            val hangup = BroadcastIntentHelper.buildHangUpIntent()
            LocalBroadcastManager.getInstance(applicationContext).sendBroadcast(hangup)
        }
    }

    private fun registerForBroadcasts() {
        val f = IntentFilter()
        for (t in BroadcastEvent.Type.values()) {
            f.addAction(t.action)
        }
        LocalBroadcastManager.getInstance(this).registerReceiver(broadcastReceiver, f)
    }

    override fun onDestroy() {
        LocalBroadcastManager.getInstance(this).unregisterReceiver(broadcastReceiver)
        jitsiView.dispose()
        JitsiMeetActivityDelegate.onHostDestroy(this)
        super.onDestroy()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        JitsiMeetActivityDelegate.onActivityResult(this, requestCode, resultCode, data)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        JitsiMeetActivityDelegate.onNewIntent(intent)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        JitsiMeetActivityDelegate.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }

    // PermissionAwareActivity methods
    override fun requestPermissions(
        permissions: Array<String>,
        requestCode: Int,
        listener: PermissionListener?
    ) {
        if (listener != null) {
            JitsiMeetActivityDelegate.requestPermissions(this, permissions, requestCode, listener)
        }
    }

    override fun shouldShowRequestPermissionRationale(permission: String): Boolean {
        return ActivityCompat.shouldShowRequestPermissionRationale(this, permission)
    }

    override fun onResume() {
        super.onResume()
        JitsiMeetActivityDelegate.onHostResume(this)
    }

    override fun onPause() {
        JitsiMeetActivityDelegate.onHostPause(this)
        super.onPause()
    }

    override fun onBackPressed() {
        super.onBackPressed()
        JitsiMeetActivityDelegate.onBackPressed()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        jitsiView.enterPictureInPicture()
    }
}


