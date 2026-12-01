package com.ezanvakti.app.util

import android.Manifest
import android.app.AlarmManager
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ActivityInteractionManager(
    private val activity: ComponentActivity,
    private val preferencesManager: PreferencesManager,
    private val storageRecoveryManager: StorageRecoveryManager
) : LifecycleEventObserver {

    private lateinit var requestPermissionLauncher: ActivityResultLauncher<Array<String>>
    private lateinit var folderPickerLauncher: ActivityResultLauncher<Uri?>

    init {
        activity.lifecycle.addObserver(this)
        registerLaunchers()
    }

    private fun registerLaunchers() {
        requestPermissionLauncher = activity.registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            permissions.forEach { (permission, isGranted) ->
                android.util.Log.d("EzanVaktiPermission", "$permission is granted: $isGranted")
            }
        }

        folderPickerLauncher = activity.registerForActivityResult(
            ActivityResultContracts.OpenDocumentTree()
        ) { uri ->
            handleFolderResult(uri)
        }
    }

    override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
        if (event == Lifecycle.Event.ON_CREATE) {
            requestInitialPermissions()
        }
    }

    private fun requestInitialPermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (permissions.isNotEmpty()) {
            requestPermissionLauncher.launch(permissions.toTypedArray())
        }
    }

    fun launchFolderPicker() {
        activity.lifecycleScope.launch {
            val lastUri = preferencesManager.storageTreeUri.first()
            val initialUri = lastUri?.let { Uri.parse(it) }
            folderPickerLauncher.launch(initialUri)
        }
    }

    private fun handleFolderResult(uri: Uri?) {
        uri?.let {
            val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            activity.contentResolver.takePersistableUriPermission(it, takeFlags)

            activity.lifecycleScope.launch {
                try {
                    preferencesManager.updateStorageTreeUri(it.toString())
                    val recoveredCount = storageRecoveryManager.recoverFiles(it) { stepMessage ->
                        activity.runOnUiThread {
                            Toast.makeText(activity, stepMessage, Toast.LENGTH_SHORT).show()
                        }
                    }
                    Toast.makeText(activity, "Kurtarma Tamamlandı: $recoveredCount dosya sisteme bağlandı.", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    android.util.Log.e("EzanVaktiSAF", "Kurtarma hatası", e)
                    Toast.makeText(activity, "Hata oluştu: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun checkSafPermissionContinuity() {
        activity.lifecycleScope.launch {
            preferencesManager.storageTreeUri.first().let { uriStr ->
                if (!uriStr.isNullOrEmpty()) {
                    val uri = Uri.parse(uriStr)
                    val hasPermission = activity.contentResolver.persistedUriPermissions.any {
                        it.uri == uri && (it.isReadPermission || it.isWritePermission)
                    }
                    if (!hasPermission) {
                        Toast.makeText(activity, "Depolama erişimi yenilenmeli. Lütfen Ayarlar -> 'Geri Getir' işlemini yapın.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }
}
