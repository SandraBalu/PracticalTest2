package ro.pub.cs.systems.eim.practicaltest02v2

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Socket
import kotlin.concurrent.thread

/**
 * CERINTA 4c: Activitate care afiseaza datele obtinute de la serverul Python
 * Se conecteaza la serverul de timp si afiseaza ora curenta in timp real
 */
class TimeServerActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "TimeServerActivity"
        // IMPORTANT: Pentru emulator, foloseste 10.0.2.2 (IP-ul host-ului)
        // Pentru telefon fizic, foloseste IP-ul real al Mac-ului
        private const val SERVER_HOST = "10.0.2.2"
        private const val SERVER_PORT = 5001
    }

    private lateinit var statusTextView: TextView
    private lateinit var timeTextView: TextView
    private lateinit var connectButton: Button
    private lateinit var disconnectButton: Button

    private var socket: Socket? = null
    private var isConnected = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_time_server)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize views
        statusTextView = findViewById(R.id.statusTextView)
        timeTextView = findViewById(R.id.timeTextView)
        connectButton = findViewById(R.id.connectButton)
        disconnectButton = findViewById(R.id.disconnectButton)

        // Set click listeners
        connectButton.setOnClickListener {
            connectToServer()
        }

        disconnectButton.setOnClickListener {
            disconnectFromServer()
        }

        Log.d(TAG, "TimeServerActivity created")
    }

    /**
     * CERINTA 4c: Conectare la serverul Python si primirea datelor
     */
    private fun connectToServer() {
        Log.d(TAG, "Attempting to connect to $SERVER_HOST:$SERVER_PORT")
        updateStatus("Connecting...")
        
        thread {
            try {
                // Creare socket si conectare la server
                socket = Socket(SERVER_HOST, SERVER_PORT)
                isConnected = true
                Log.i(TAG, "Connected to server successfully")
                
                handler.post {
                    updateStatus("Connected to $SERVER_HOST:$SERVER_PORT")
                    connectButton.isEnabled = false
                    disconnectButton.isEnabled = true
                    Toast.makeText(this, "Connected!", Toast.LENGTH_SHORT).show()
                }

                // Citire date de la server intr-o bucla
                val reader = BufferedReader(InputStreamReader(socket!!.getInputStream()))
                
                while (isConnected) {
                    val line = reader.readLine() ?: break
                    val time = line.trim()
                    Log.d(TAG, "Received time from server: $time")
                    
                    // CERINTA 4c: Afisarea datelor obtinute de la server in UI
                    handler.post {
                        timeTextView.text = time
                    }
                }
                
            } catch (e: Exception) {
                Log.e(TAG, "Connection error: ${e.message}", e)
                handler.post {
                    updateStatus("Error: ${e.message}")
        timeTextView.text = ""
                    connectButton.isEnabled = true
                    disconnectButton.isEnabled = false
                    Toast.makeText(this, "Connection failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } finally {
                isConnected = false
                socket?.close()
                socket = null
            }
        }
    }

    /**
     * Deconectare de la server
     */
    private fun disconnectFromServer() {
        Log.d(TAG, "Disconnecting from server")
        isConnected = false
        
        thread {
            try {
                socket?.close()
            } catch (e: Exception) {
                Log.e(TAG, "Error closing socket: ${e.message}")
            }
        }
        
        updateStatus("Disconnected")
        timeTextView.text = ""
        connectButton.isEnabled = true
        disconnectButton.isEnabled = false
        Toast.makeText(this, "Disconnected", Toast.LENGTH_SHORT).show()
    }

    private fun updateStatus(status: String) {
        statusTextView.text = "Status: $status"
    }

    override fun onDestroy() {
        super.onDestroy()
        disconnectFromServer()
        Log.d(TAG, "TimeServerActivity destroyed")
    }
}
