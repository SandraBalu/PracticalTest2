package ro.pub.cs.systems.eim.practicaltest02v2

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class PracticalTest02v2MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "DictionaryClient"
        const val ACTION_DEFINITION_RECEIVED = "ro.pub.cs.systems.eim.practicaltest02v2.DEFINITION_RECEIVED"
        const val EXTRA_DEFINITION = "definition"
        const val EXTRA_WORD = "word"
    }

    private lateinit var wordEditText: EditText
    private lateinit var searchButton: Button
    private lateinit var definitionTextView: TextView

    // ================================================================================
    // CERINTA 3c: BroadcastReceiver - primeste broadcast-ul si afiseaza in UI
    // La primirea broadcast-ului, receiver-ul actualizeaza interfata grafica
    // ================================================================================
    private val definitionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            Log.d(TAG, "=== BROADCAST RECEIVED ===")
            val word = intent?.getStringExtra(EXTRA_WORD) ?: ""
            val definition = intent?.getStringExtra(EXTRA_DEFINITION) ?: "No definition"
            Log.i(TAG, "Receiver got definition for '$word': $definition")
            
            // CERINTA 3c: Afisare in interfata grafica din BroadcastReceiver
            definitionTextView.text = definition
            Toast.makeText(context, "Definition received via Broadcast!", Toast.LENGTH_SHORT).show()
            Log.d(TAG, "UI updated from BroadcastReceiver")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_practical_test02v2_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize views
        wordEditText = findViewById(R.id.wordEditText)
        searchButton = findViewById(R.id.searchButton)
        definitionTextView = findViewById(R.id.definitionTextView)

        // CERINTA 3c: Inregistrare BroadcastReceiver pentru a primi definitia
        val filter = IntentFilter(ACTION_DEFINITION_RECEIVED)
        androidx.core.content.ContextCompat.registerReceiver(
            this,
            definitionReceiver,
            filter,
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
        Log.d(TAG, "BroadcastReceiver registered for action: $ACTION_DEFINITION_RECEIVED")

        // Set click listener for search button
        searchButton.setOnClickListener {
            val word = wordEditText.text.toString().trim()
            if (word.isNotEmpty()) {
                searchWord(word)
            } else {
                Toast.makeText(this, "Please enter a word", Toast.LENGTH_SHORT).show()
            }
        }

        // CERINTA 4c: Buton pentru a deschide activitatea Time Server
        findViewById<Button>(R.id.timeServerButton).setOnClickListener {
            val intent = Intent(this, TimeServerActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Unregister BroadcastReceiver
        unregisterReceiver(definitionReceiver)
        Log.d(TAG, "BroadcastReceiver unregistered")
    }

    // ================================================================================
    // CERINTA 3a: Primirea informatiilor de la serviciul web (LOGCAT)
    // Functia searchWord face request HTTP catre API-ul de dictionar
    // Si logheaza raspunsul primit in Logcat
    // ================================================================================
    private fun searchWord(word: String) {
        definitionTextView.text = "Searching..."
        Log.d(TAG, "Starting search for word: $word")

        thread {
            try {
                // CERINTA 3a: Interogare serviciu web
                val url = URL("https://api.dictionaryapi.dev/api/v2/entries/en/$word")
                Log.d(TAG, "Requesting URL: $url")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val responseCode = connection.responseCode
                // CERINTA 3a: Logare response code in Logcat
                Log.d(TAG, "Response code: $responseCode")
                
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val reader = BufferedReader(InputStreamReader(connection.inputStream))
                    val response = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        response.append(line)
                    }
                    reader.close()

                    // CERINTA 3a: Logare raspuns JSON primit de la serviciul web in Logcat
                    Log.i(TAG, "Received JSON response: ${response.toString()}")

                    // CERINTA 3b: Parsare raspuns si extragere prima definitie
                    val definition = extractFirstDefinition(response.toString())
                    Log.i(TAG, "Extracted first definition: $definition")

                    // CERINTA 3c: Trimitere broadcast cu definitia
                    sendDefinitionBroadcast(word, definition)

                } else {
                    Log.w(TAG, "Word not found or error, response code: $responseCode")
                    runOnUiThread {
                        definitionTextView.text = "Word not found or error occurred"
                    }
                }
                connection.disconnect()
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching definition: ${e.message}", e)
                runOnUiThread {
                    definitionTextView.text = "Error: ${e.message}"
                }
            }
        }
    }

    // ================================================================================
    // CERINTA 3c: Emitere broadcast la primirea definitiei
    // Trimite un broadcast cu definitia extrasa, care va fi primit de receiver
    // ================================================================================
    private fun sendDefinitionBroadcast(word: String, definition: String) {
        Log.d(TAG, "=== SENDING BROADCAST ===")
        Log.d(TAG, "Broadcasting definition for word: $word")
        
        val intent = Intent(ACTION_DEFINITION_RECEIVED).apply {
            setPackage(packageName)
            putExtra(EXTRA_WORD, word)
            putExtra(EXTRA_DEFINITION, definition)
        }
        
        sendBroadcast(intent)
        Log.i(TAG, "Broadcast sent with action: $ACTION_DEFINITION_RECEIVED")
    }

    // ================================================================================
    // CERINTA 3b: Parsarea raspunsului in formatul dorit de client (LOGCAT)
    // Extrage prima definitie din JSON si logheaza fiecare pas al parsarii
    // ================================================================================
    private fun extractFirstDefinition(jsonString: String): String {
        Log.d(TAG, "=== PARSING JSON RESPONSE ===")
        return try {
            val jsonArray = JSONArray(jsonString)
            // CERINTA 3b: Logare numar entries parsate
            Log.d(TAG, "Parsed JSON array with ${jsonArray.length()} entries")
            
            if (jsonArray.length() > 0) {
                val firstEntry = jsonArray.getJSONObject(0)
                val word = firstEntry.optString("word", "unknown")
                // CERINTA 3b: Logare cuvant procesat
                Log.d(TAG, "Processing word: $word")
                
                val meanings = firstEntry.getJSONArray("meanings")
                // CERINTA 3b: Logare numar meanings gasite
                Log.d(TAG, "Found ${meanings.length()} meanings")
                
                if (meanings.length() > 0) {
                    val firstMeaning = meanings.getJSONObject(0)
                    val partOfSpeech = firstMeaning.optString("partOfSpeech", "unknown")
                    // CERINTA 3b: Logare part of speech
                    Log.d(TAG, "First meaning - Part of speech: $partOfSpeech")
                    
                    val definitions = firstMeaning.getJSONArray("definitions")
                    // CERINTA 3b: Logare numar definitii
                    Log.d(TAG, "Found ${definitions.length()} definitions")
                    
                    if (definitions.length() > 0) {
                        val firstDefinition = definitions.getJSONObject(0)
                        val definitionText = firstDefinition.getString("definition")
                        // CERINTA 3b: Logare rezultat final parsat pentru client
                        Log.i(TAG, "=== PARSED RESULT FOR CLIENT ===")
                        Log.i(TAG, "First definition: $definitionText")
                        definitionText
                    } else {
                        Log.w(TAG, "No definitions found in meanings")
                        "No definition found"
                    }
                } else {
                    Log.w(TAG, "No meanings found in entry")
                    "No meanings found"
                }
            } else {
                Log.w(TAG, "Empty JSON array")
                "No results found"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing JSON: ${e.message}")
            "Error parsing response: ${e.message}"
        }
    }
}