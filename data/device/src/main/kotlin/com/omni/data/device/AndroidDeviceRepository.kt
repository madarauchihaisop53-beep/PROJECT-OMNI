package com.omni.data.device

import android.content.Context
import android.content.res.Resources
import android.os.Build
import android.provider.Settings
import com.omni.core.common.TimeProvider
import com.omni.core.model.DeviceInfo
import com.omni.domain.DeviceRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Collects device identity using only normal, permission-free Android APIs:
 * `android.os.Build` fields, `Settings.Global.DEVICE_NAME` (the user-visible
 * device name, no permission required) and system display metrics.
 *
 * Nothing here is manufacturer-specific; any device exposing these standard
 * fields works, and fields a manufacturer leaves blank surface as UNKNOWN.
 */
@Singleton
class AndroidDeviceRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timeProvider: TimeProvider
) : DeviceRepository {

    override suspend fun getDeviceInfo(): DeviceInfo {
        val metrics = Resources.getSystem().displayMetrics
        val deviceName = try {
            Settings.Global.getString(
                context.contentResolver,
                Settings.Global.DEVICE_NAME
            )
        } catch (e: Exception) {
            null
        }

        val raw = RawDeviceInfo(
            manufacturer = Build.MANUFACTURER,
            brand = Build.BRAND,
            model = Build.MODEL,
            deviceCodename = Build.DEVICE,
            productCodename = Build.PRODUCT,
            deviceName = deviceName,
            hardware = Build.HARDWARE,
            board = Build.BOARD,
            androidVersionRelease = Build.VERSION.RELEASE,
            androidSdkInt = Build.VERSION.SDK_INT,
            buildId = Build.ID,
            buildIncremental = Build.VERSION.INCREMENTAL,
            buildCodename = Build.VERSION.CODENAME,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty(),
            screenWidthPx = metrics.widthPixels,
            screenHeightPx = metrics.heightPixels,
            screenDensityDpi = metrics.densityDpi
        )
        return DeviceInfoMapper.fromRaw(raw, timeProvider.nowEpochMs())
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DeviceModule {

    @Binds
    @Singleton
    abstract fun bindDeviceRepository(repository: AndroidDeviceRepository): DeviceRepository
}
