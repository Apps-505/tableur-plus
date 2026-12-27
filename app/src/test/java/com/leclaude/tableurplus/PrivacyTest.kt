package com.leclaude.tableurplus

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** Ce que promet `PRIVACY.md` : si ce test échoue, une bibliothèque ou un changement demande une autorisation. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class PrivacyTest {

    @Test
    fun `the app asks for no permission, not even internet access`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val requested = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty()
            // Autorisation interne d'AndroidX, propre à l'application et sans effet pour l'utilisateur.
            .filterNot { it.startsWith(context.packageName) }
        assertEquals(emptyList(), requested)
    }
}
