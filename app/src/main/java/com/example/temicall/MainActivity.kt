package com.example.temicall

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.robotemi.sdk.Robot
import com.robotemi.sdk.UserInfo
import com.robotemi.sdk.listeners.OnRobotReadyListener

/**
 * One big button that starts a temi video call (telepresence) to a healthcare professional.
 * The professional must be a contact of this robot (added through the temi app or temi Center).
 */
class MainActivity : AppCompatActivity(), OnRobotReadyListener {

    // ---------------- Settings you can change ----------------

    // The name of the healthcare professional, exactly as it appears in temi's contact list.
    // Leave it empty ("") to call the first contact in the list.
    private val professionalName = "Felix"

    // Texts on the screen (Dutch). Change them to English if you like.
    private val titleText = "Contact met uw zorgverlener"
    private val buttonText = "Bel de zorgverlener"
    private val callingText = "Bezig met bellen met"
    private val noContactText = "Geen contactpersoon gevonden. Voeg een contact toe in de temi-app."
    private val notReadyText = "De robot is nog niet klaar. Probeer het zo opnieuw."

    // ---------------------------------------------------------

    private val robot: Robot = Robot.getInstance()
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var callButton: Button
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            setBackgroundColor(Color.WHITE)
        }

        val title = TextView(this).apply {
            text = titleText
            textSize = 36f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
        }

        callButton = Button(this).apply {
            text = buttonText
            textSize = 40f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#2E7D32"))
            setOnClickListener { callProfessional() }
        }

        statusView = TextView(this).apply {
            textSize = 26f
            gravity = Gravity.CENTER
            setTextColor(Color.DKGRAY)
        }

        root.addView(
            title,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { bottomMargin = 64 }
        )
        root.addView(
            callButton,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 400)
        )
        root.addView(
            statusView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = 64 }
        )
        setContentView(root)
    }

    override fun onStart() {
        super.onStart()
        robot.addOnRobotReadyListener(this)
    }

    override fun onStop() {
        robot.removeOnRobotReadyListener(this)
        super.onStop()
    }

    // Called when the connection with the robot is ready.
    override fun onRobotReady(isReady: Boolean) {
        if (!isReady) return
        val contacts = robot.allContact
        val names = contacts.joinToString(", ") { it.name ?: "?" }
        android.util.Log.d("TemiCall", "Contacts on this robot: $names")
        val contact = findProfessional()
        runOnUiThread {
            statusView.text = if (contact == null) noContactText else "Contact: ${contact.name}"
        }
    }

    private fun findProfessional(): UserInfo? {
        val contacts = robot.allContact
        if (contacts.isEmpty()) return null
        if (professionalName.isBlank()) return contacts.first()
        return contacts.firstOrNull { it.name.equals(professionalName, ignoreCase = true) }
    }

    private fun callProfessional() {
        if (!robot.isReady) {
            statusView.text = notReadyText
            return
        }
        val contact = findProfessional()
        if (contact == null) {
            statusView.text = noContactText
            return
        }

        statusView.text = "$callingText ${contact.name}..."

        // Stop accidental double presses for a few seconds.
        callButton.isEnabled = false
        handler.postDelayed({ callButton.isEnabled = true }, 8000)

        // Starts the temi video call (telepresence) to the contact.
        robot.startTelepresence(contact.name ?: "", contact.userId)
    }
}