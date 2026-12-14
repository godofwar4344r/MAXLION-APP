package com.shreemadhav.maxxlion

import android.app.Application
import com.shreemadhav.maxxlion.core.ble.BleBmsManager
import com.shreemadhav.maxxlion.core.network.InverterApiClient
import com.shreemadhav.maxxlion.core.network.SoftApNetworkBinder
import com.shreemadhav.maxxlion.core.sync.CloudSyncClient
import com.shreemadhav.maxxlion.core.sync.TelemetryQueueStore

class MaxxlionApp : Application() {
    lateinit var networkBinder: SoftApNetworkBinder
        private set
    lateinit var inverterApiClient: InverterApiClient
        private set
    lateinit var bleBmsManager: BleBmsManager
        private set
    lateinit var queueStore: TelemetryQueueStore
        private set
    lateinit var cloudSyncClient: CloudSyncClient
        private set

    override fun onCreate() {
        super.onCreate()
        networkBinder = SoftApNetworkBinder(this)
        inverterApiClient = InverterApiClient(networkBinder)
        bleBmsManager = BleBmsManager(this)
        queueStore = TelemetryQueueStore(this)
        cloudSyncClient = CloudSyncClient(this)
    }

    override fun onTerminate() {
        networkBinder.cleanup()
        bleBmsManager.cleanup()
        super.onTerminate()
    }
}
