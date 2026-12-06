package dz.abizatourism.app

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

interface AbizaApi {
    // مسار القراءة العام للحالة (بدون الحاجة لتسجيل دخول لوحة الإدارة)
    @GET("api/state")
    suspend fun getPublicState(): SiteState

    // مسار احتياطي في حال كان الخادم يتيح القراءة عبر /admin/api/state
    @GET("admin/api/state")
    suspend fun getAdminState(): SiteState

    @POST("api/book")
    suspend fun book(@Body req: BookRequest): BookResponse

    @POST("api/status")
    suspend fun checkStatus(@Body req: StatusRequest): StatusResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://abizatourism.pythonanywhere.com/"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val api: AbizaApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AbizaApi::class.java)
    }
}
