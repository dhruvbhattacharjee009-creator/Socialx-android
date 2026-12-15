package com.socialx.android.data
import android.content.Context
import com.google.gson.Gson
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
interface SocialXApi {
 @POST("api/auth/login") suspend fun login(@Body body:Map<String,String>):Response<AuthResponse>
 @POST("api/auth/register") suspend fun register(@Body body:Map<String,String>):Response<AuthResponse>
 @POST("api/auth/forgot-password") suspend fun forgotPassword(@Body body:Map<String,String>):Response<Map<String,Any>>
 @HTTP(method="DELETE",path="api/auth/delete-account",hasBody=true) suspend fun deleteAccount(@Body body:Map<String,String>):Response<Map<String,Any>>
 @POST("api/auth/logout") suspend fun logout():Response<Map<String,Any>>
 @GET("api/auth/me") suspend fun me():Response<AuthResponse>
 @GET("api/posts") suspend fun posts(@Query("feed") feed:String):Response<FeedResponse>
 @GET("api/saved-posts") suspend fun savedPosts():Response<FeedResponse>
 @POST("api/saved-posts") suspend fun savePost(@Body body:Map<String,String>):Response<Map<String,Any>>
 @HTTP(method="DELETE",path="api/saved-posts",hasBody=true) suspend fun unsavePost(@Body body:Map<String,String>):Response<Map<String,Any>>
 @POST("api/posts") suspend fun createPost(@Body body:Map<String,String>):Response<Map<String,Any>>
 @POST("api/safety/report") suspend fun reportContent(@Body body:Map<String,String>):Response<Map<String,Any>>
 @POST("api/posts/{id}/like") suspend fun like(@Path("id") id:String):Response<Map<String,Any>>
 @GET("api/posts/{id}/comments") suspend fun comments(@Path("id") id:String):Response<CommentsResponse>
 @POST("api/posts/{id}/comments") suspend fun addComment(@Path("id") id:String,@Body body:Map<String,String>):Response<NewCommentResponse>
 @POST("api/posts/{id}/repost") suspend fun repost(@Path("id") id:String,@Body body:Map<String,String>):Response<RepostResponse>
 @DELETE("api/posts/{id}/repost") suspend fun removeRepost(@Path("id") id:String):Response<RepostResponse>
 @GET("api/profile") suspend fun profile():Response<ProfileResponse>
 @GET("api/profile/{username}") suspend fun publicProfile(@Path(value="username",encoded=true) username:String):Response<PublicProfileResponse>
 @GET("api/users/{id}/connections") suspend fun connections(@Path("id") id:String,@Query("type") type:String):Response<MembersResponse>
 @PUT("api/profile") suspend fun updateProfile(@Body body:Map<String,Any>):Response<ProfileResponse>
 @GET("api/discover") suspend fun discover(@Query("q") query:String=""):Response<MembersResponse>
 @POST("api/users/{id}/follow") suspend fun toggleFollow(@Path("id") id:String):Response<FollowResponse>
 @GET("api/conversations") suspend fun conversations():Response<ConversationsResponse>
 @POST("api/conversations") suspend fun createConversation(@Body body:Map<String,Any>):Response<ConversationCreatedResponse>
 @GET("api/conversations/{id}/messages") suspend fun messages(@Path("id") id:String):Response<MessagesResponse>
 @POST("api/conversations/{id}/messages") suspend fun sendMessage(@Path("id") id:String,@Body body:Map<String,String>):Response<SentMessageResponse>
 @DELETE("api/conversations/{id}/messages/{messageId}") suspend fun unsendMessage(@Path("id") id:String,@Path("messageId") messageId:String):Response<Map<String,Any>>
 @GET("api/conversations/{id}/nickname") suspend fun nickname(@Path("id") id:String):Response<NicknameResponse>
 @PUT("api/conversations/{id}/nickname") suspend fun setNickname(@Path("id") id:String,@Body body:Map<String,String>):Response<NicknameResponse>
 @GET("api/settings") suspend fun settings():Response<ReadReceiptSettings>
 @PATCH("api/settings") suspend fun updateSettings(@Body body:Map<String,Boolean>):Response<ReadReceiptSettings>
 @GET("api/notifications") suspend fun notifications():Response<NotificationsResponse>
 @PATCH("api/notifications") suspend fun markNotificationsRead(@Body body:Map<String,String> = emptyMap()):Response<Map<String,Any>>
 @GET("api/moments") suspend fun moments():Response<MomentsResponse>
 @POST("api/moments") suspend fun createMoment(@Body body:Map<String,String>):Response<CreatedMomentResponse>
 @POST("api/moments/{id}/view") suspend fun viewMoment(@Path("id") id:String):Response<Map<String,Any>>
 @POST("api/moments/{id}/reaction") suspend fun reactToMoment(@Path("id") id:String,@Body body:Map<String,String>):Response<Map<String,Any>>
}
object ApiClient {
 @Volatile private var instance:SocialXApi?=null
 @Volatile private var cookieJar:SessionCookieJar?=null
 fun api(context:Context):SocialXApi=instance?:synchronized(this){instance?:run{
  val jar=SessionCookieJar(context.applicationContext);cookieJar=jar
  val client=OkHttpClient.Builder().cookieJar(jar).connectTimeout(20,java.util.concurrent.TimeUnit.SECONDS).readTimeout(25,java.util.concurrent.TimeUnit.SECONDS).writeTimeout(20,java.util.concurrent.TimeUnit.SECONDS).build()
  Retrofit.Builder().baseUrl(com.socialx.android.BuildConfig.SOCIALX_API_BASE_URL).client(client).addConverterFactory(GsonConverterFactory.create(Gson())).build().create(SocialXApi::class.java).also{instance=it}
 }}
 fun clearSession(){cookieJar?.clear()}
}
suspend fun <T> Response<T>.errorText():String {
 val raw=errorBody()?.string()
 return try{Gson().fromJson(raw,Map::class.java)?.get("error")?.toString()?: "Request failed (${code()})."}catch(_:Exception){"Request failed (${code()})."}
}
