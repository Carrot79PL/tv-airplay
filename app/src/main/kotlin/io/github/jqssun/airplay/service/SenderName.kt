package io.github.jqssun.airplay.service

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The protocol library does not pass the sender's name on. Its remote-control service tells the address, and a Mac
 * announces its name under the same address; an iPhone does not, so the name may stay unknown.
 */
class SenderName(ctx: Context) {
    val name = MutableStateFlow<String?>(null)
    private val nsd = ctx.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val main = Handler(Looper.getMainLooper())
    private var run = 0
    private var listener: NsdManager.DiscoveryListener? = null

    fun reset() = main.post { run++; stop(); name.value = null }

    fun find(dacpId: String) = main.post {
        val me = ++run
        stop()
        resolve(NsdServiceInfo().apply { serviceType = "_dacp._tcp"; serviceName = "iTunes_Ctrl_$dacpId" }) { who ->
            if (me == run && who.isNotEmpty()) search(me, who)
        }
    }

    private fun search(me: Int, who: Set<String>) {
        val found = ArrayDeque<NsdServiceInfo>()
        var busy = false
        fun next() {
            if (me != run || busy) return
            val s = found.removeFirstOrNull() ?: return
            busy = true
            resolve(s) { a ->
                busy = false
                if (me == run && a.any { it in who }) { name.value = s.serviceName; stop() } else next()
            }
        }
        val l = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(s: NsdServiceInfo) { main.post { found.add(s); next() } }
            override fun onServiceLost(s: NsdServiceInfo) {}
            override fun onDiscoveryStarted(t: String) {}
            override fun onDiscoveryStopped(t: String) {}
            override fun onStartDiscoveryFailed(t: String, e: Int) {}
            override fun onStopDiscoveryFailed(t: String, e: Int) {}
        }
        listener = l
        runCatching { nsd.discoverServices("_airplay._tcp", NsdManager.PROTOCOL_DNS_SD, l) }
        main.postDelayed({ if (me == run) stop() }, 8000)
    }

    private fun stop() {
        listener?.let { runCatching { nsd.stopServiceDiscovery(it) } }
        listener = null
    }

    @Suppress("DEPRECATION")
    private fun resolve(s: NsdServiceInfo, done: (Set<String>) -> Unit) {
        val l = object : NsdManager.ResolveListener {
            override fun onResolveFailed(i: NsdServiceInfo, e: Int) { main.post { done(emptySet()) } }
            override fun onServiceResolved(i: NsdServiceInfo) {
                val all = if (Build.VERSION.SDK_INT >= 34) i.hostAddresses else listOfNotNull(i.host)
                main.post { done(all.mapNotNull { it.hostAddress?.substringBefore('%') }.toSet()) }
            }
        }
        runCatching { nsd.resolveService(s, l) }.onFailure { done(emptySet()) }
    }
}
