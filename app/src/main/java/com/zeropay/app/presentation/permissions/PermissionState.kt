package com.zeropay.app.presentation.permissions

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Camera permission is requested only by ScanScreen. */
fun openAppDetailsSettings(context: Context) {
    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
