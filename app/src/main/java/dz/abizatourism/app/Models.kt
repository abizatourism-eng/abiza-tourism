package dz.abizatourism.app

data class SiteState(
    val trips: List<Trip> = emptyList(),
    val ph1: String? = null,
    val ph2: String? = null,
    val ph3: String? = null,
    val wa: String? = null,
    val adr: String? = null,
    val adrf: String? = null,
    val logo: String? = null
)

data class Trip(
    val cat: String? = "trip",
    val ar: String? = "",
    val fr: String? = "",
    val da: String? = "",
    val df: String? = "",
    val p: String? = "",
    val dt: String? = "",
    val end_date: String? = "",
    val n: String? = "",
    val hm: String? = "",
    val hd: String? = "",
    val hdist: String? = "",
    val al: String? = "",
    val r2: String? = "",
    val r3: String? = "",
    val r4: String? = "",
    val inc: String? = "",
    val nt: String? = ""
)

data class BookRequest(
    val kind: String,
    val trip: String,
    val fn: String,
    val ln: String,
    val n: String,
    val ph: String,
    val quote: String = ""
)

data class BookResponse(
    val rno: String?,
    val pin: String?,
    val quote: String?,
    val url: String?
)

data class StatusRequest(
    val fn: String,
    val ln: String,
    val ph: String,
    val pin: String
)

data class StatusItem(
    val id: Int?,
    val rno: String?,
    val trip: String?,
    val status: String?,
    val quote: String?,
    val reason: String?,
    val note: String?
)

data class StatusResponse(
    val items: List<StatusItem>?
)
