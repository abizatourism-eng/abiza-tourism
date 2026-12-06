package dz.abizatourism.app

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.gson.Gson
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tripsContainer: LinearLayout
    private lateinit var tvStatusSync: TextView
    private val gson = Gson()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        val title = TextView(this).apply {
            text = "وكالة عبيزة للسياحة والأسفار – آفلو"
            textSize = 22f
            setPadding(0, 0, 0, 8)
        }

        tvStatusSync = TextView(this).apply {
            text = "جاري مزامنة العروض مع لوحة الإدارة..."
            textSize = 13f
            setPadding(0, 0, 0, 16)
        }

        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val btnRefresh = Button(this).apply {
            text = "🔄 تحديث"
            setOnClickListener { syncStateFromAdmin(showToast = true) }
        }

        val btnCheckStatus = Button(this).apply {
            text = "🔎 استعلام (PIN)"
            setOnClickListener { showStatusDialog() }
        }

        actionsRow.addView(btnRefresh)
        actionsRow.addView(btnCheckStatus)

        tripsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 20, 0, 0)
        }

        layout.addView(title)
        layout.addView(tvStatusSync)
        layout.addView(actionsRow)
        layout.addView(tripsContainer)
        root.addView(layout)
        setContentView(root)

        loadCachedState()?.let { renderTrips(it) }
        syncStateFromAdmin(showToast = false)
    }

    override fun onResume() {
        super.onResume()
        syncStateFromAdmin(showToast = false)
    }

    private fun isExpired(endDate: String?): Boolean {
        val raw = endDate?.trim().orEmpty()
        if (!raw.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) return false
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return raw < today
    }

    private fun catBadge(cat: String?): String = when (cat) {
        "domestic" -> "🏜️ سياحة داخلية"
        "organized" -> "🧭 رحلة منظمة"
        else -> "🕋 عمرة"
    }

    private fun fetchLatestState(): SiteState {
        return try {
            RetrofitClient.api.getPublicState()
        } catch (_: Exception) {
            RetrofitClient.api.getAdminState()
        }
    }

    private fun syncStateFromAdmin(showToast: Boolean) {
        tvStatusSync.text = "⏳ جاري جلب أحدث العروض والتعديلات..."
        lifecycleScope.launch {
            try {
                val state = fetchLatestState()
                saveCachedState(state)
                renderTrips(state)
                tvStatusSync.text = "✅ متصل بلوحة الإدارة — آخر مزامنة الآن"
                if (showToast) {
                    Toast.makeText(this@MainActivity, "تم تحديث العروض بنجاح", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                tvStatusSync.text = "⚠️ تعذر الاتصال المباشر — يتم عرض آخر نسخة محفوظة"
                if (showToast) {
                    Toast.makeText(this@MainActivity, "تعذر التحديث من الخادم", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun renderTrips(state: SiteState) {
        tripsContainer.removeAllViews()
        val activeTrips = state.trips.filter { !isExpired(it.end_date) }

        if (activeTrips.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "لا توجد عروض نشطة حالياً."
                textSize = 16f
            }
            tripsContainer.addView(emptyTv)
            return
        }

        for (trip in activeTrips) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24, 24, 24, 24)
            }

            val tvHeader = TextView(this).apply {
                text = "${catBadge(trip.cat)} | ${trip.ar.orEmpty()}"
                textSize = 18f
            }

            val priceText = if (!trip.p.isNullOrBlank()) "السعر: ${trip.p}" else "السعر عند الاتصال"
            val metaLines = listOfNotNull(
                trip.da?.takeIf { it.isNotBlank() },
                priceText,
                trip.dt?.takeIf { it.isNotBlank() }?.let { "التاريخ: $it" },
                trip.n?.takeIf { it.isNotBlank() }?.let { "المدة: $it" },
                trip.hm?.takeIf { it.isNotBlank() }?.let { "الفندق 1: $it" },
                trip.hd?.takeIf { it.isNotBlank() }?.let { "الفندق 2: $it" },
                trip.al?.takeIf { it.isNotBlank() }?.let { "النقل: $it" },
                trip.r2?.takeIf { it.isNotBlank() }?.let { "ثنائية: $it" },
                trip.r3?.takeIf { it.isNotBlank() }?.let { "ثلاثية: $it" },
                trip.r4?.takeIf { it.isNotBlank() }?.let { "رباعية: $it" }
            ).joinToString("\n")

            val tvDetails = TextView(this).apply {
                text = metaLines
                setPadding(0, 8, 0, 12)
            }

            val btnBook = Button(this).apply {
                text = "احجز هذه الرحلة"
                setOnClickListener { showBookDialog(trip) }
            }

            card.addView(tvHeader)
            card.addView(tvDetails)
            card.addView(btnBook)
            tripsContainer.addView(card)
        }
    }

    private fun saveCachedState(state: SiteState) {
        val prefs = getSharedPreferences("abiza_cache", Context.MODE_PRIVATE)
        prefs.edit().putString("site_state_json", gson.toJson(state)).apply()
    }

    private fun loadCachedState(): SiteState? {
        val prefs = getSharedPreferences("abiza_cache", Context.MODE_PRIVATE)
        val json = prefs.getString("site_state_json", null) ?: return null
        return try {
            gson.fromJson(json, SiteState::class.java)
        } catch (e: Exception) {
            null
        }
    }

    private fun showBookDialog(trip: Trip) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 10)
        }
        val etFn = EditText(this).apply { hint = "الاسم" }
        val etLn = EditText(this).apply { hint = "اللقب" }
        val etN = EditText(this).apply { hint = "عدد الأفراد" }
        val etPh = EditText(this).apply { hint = "رقم الهاتف" }
        box.addView(etFn); box.addView(etLn); box.addView(etN); box.addView(etPh)

        AlertDialog.Builder(this)
            .setTitle("حجز: ${trip.ar.orEmpty()}")
            .setView(box)
            .setPositiveButton("إرسال الطلب") { _, _ ->
                lifecycleScope.launch {
                    try {
                        val res = RetrofitClient.api.book(
                            BookRequest(
                                kind = trip.cat ?: "trip",
                                trip = trip.ar ?: "",
                                fn = etFn.text.toString().trim(),
                                ln = etLn.text.toString().trim(),
                                n = etN.text.toString().trim(),
                                ph = etPh.text.toString().trim(),
                                quote = trip.p ?: ""
                            )
                        )
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("تم التسجيل بنجاح")
                            .setMessage("رقم الوصل: ${res.rno}\nالرمز السري (PIN): ${res.pin}")
                            .setPositiveButton("حسناً", null)
                            .show()
                    } catch (e: Exception) {
                        Toast.makeText(this@MainActivity, "فشل إرسال الطلب", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun showStatusDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 10)
        }
        val etFn = EditText(this).apply { hint = "الاسم" }
        val etLn = EditText(this).apply { hint = "اللقب" }
        val etPh = EditText(this).apply { hint = "رقم الهاتف" }
        val etPin = EditText(this).apply { hint = "الرمز السري (4 أرقام)" }
        box.addView(etFn); box.addView(etLn); box.addView(etPh); box.addView(etPin)

        AlertDialog.Builder(this)
            .setTitle("استعلام عن حالة الطلب")
            .setView(box)
            .setPositiveButton("استعلام") { _, _ ->
                lifecycleScope.launch {
                    try {
                        val res = RetrofitClient.api.checkStatus(
                            StatusRequest(
                                fn = etFn.text.toString().trim(),
                                ln = etLn.text.toString().trim(),
                                ph = etPh.text.toString().trim(),
                                pin = etPin.text.toString().trim()
                            )
                        )
                        val msg = res.items?.joinToString("\n---\n") {
                            "${it.trip}\nالحالة: ${it.status}\nالتسعيرة: ${it.quote ?: "قيد الدراسة"}"
                        } ?: "لا توجد طلبات مطابقة"
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("نتيجة الاستعلام")
                            .setMessage(msg)
                            .setPositiveButton("إغلاق", null)
                            .show()
                    } catch (e: Exception) {
                        Toast.makeText(this@MainActivity, "تعذر الاستعلام", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }
}
