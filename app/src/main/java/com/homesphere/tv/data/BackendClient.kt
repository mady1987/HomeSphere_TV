package com.homesphere.tv.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class BackendClient(private val store: BackendDeviceStore) {
    data class Status(val state:String,val message:String,val connected:Boolean)
    data class Pairing(val id:String)
    suspend fun enroll(base:String,code:String) = withContext(Dispatchers.IO) {
        val origin=java.net.URI(base.trimEnd('/'))
        require(origin.scheme.equals("https",true) && origin.host!=null && origin.userInfo==null && origin.query==null && origin.fragment==null && (origin.path.isNullOrEmpty() || origin.path=="/")) { "Enter a plain HTTPS backend address such as https://192.168.1.20:8443." }
        val baseUrl="https://${origin.rawAuthority}"
        val response=call(baseUrl+"/api/v1/tv/enroll","POST",null,JSONObject().put("code",code))
        store.save(baseUrl,response.getString("deviceToken"))
    }
    suspend fun createPairing() = withContext(Dispatchers.IO) {
        val data=authorized("/api/v1/tv/pairings","POST"); Pairing(data.getString("pairingId"))
    }
    suspend fun qr(id:String):Bitmap=withContext(Dispatchers.IO) {
        val c=connection(url("/api/v1/tv/pairings/$id/qr"),"GET"); authorize(c); c.inputStream.use { BitmapFactory.decodeStream(it) ?: error("Invalid QR image") }
    }
    suspend fun pairingStatus(id:String)=withContext(Dispatchers.IO) { status(authorized("/api/v1/tv/pairings/$id","GET")) }
    suspend fun approve(id:String)=withContext(Dispatchers.IO) { status(authorized("/api/v1/tv/pairings/$id/approve","POST")) }
    suspend fun reject(id:String)=withContext(Dispatchers.IO) { status(authorized("/api/v1/tv/pairings/$id/reject","POST")) }
    suspend fun providerStatus()=withContext(Dispatchers.IO) { status(authorized("/api/v1/tv/provider","GET")) }
    suspend fun disconnect()=withContext(Dispatchers.IO) { status(authorized("/api/v1/tv/provider","DELETE")) }
    suspend fun test()=withContext(Dispatchers.IO) { status(authorized("/api/v1/tv/provider/test","POST")) }
    suspend fun chat(question:String,history:List<Pair<String,String>>)=withContext(Dispatchers.IO) {
        val messages=JSONArray().apply { history.takeLast(10).forEach { put(JSONObject().put("role",it.first).put("content",it.second.take(4000))) } }
        authorized("/api/v1/tv/assistant/message","POST",JSONObject().put("question",question).put("history",messages)).getString("answer")
    }
    private fun status(o:JSONObject)=Status(o.optString("state"),o.optString("message"),o.optBoolean("connected"))
    private fun url(path:String)=URL((store.baseUrl() ?: error("Enter the backend HTTPS address first.")).trimEnd('/')+path)
    private fun authorized(path:String,method:String,body:JSONObject?=null):JSONObject { val c=connection(url(path),method); authorize(c); if(body!=null){c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.outputStream.use{it.write(body.toString().toByteArray())}}; return read(c) }
    private fun call(raw:String,method:String,token:String?,body:JSONObject):JSONObject { val c=connection(URL(raw),method); if(token!=null)c.setRequestProperty("Authorization","Bearer $token");c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.outputStream.use{it.write(body.toString().toByteArray())};return read(c) }
    private fun connection(url:URL,method:String)= (url.openConnection() as HttpURLConnection).apply { requestMethod=method;connectTimeout=12000;readTimeout=90000;setRequestProperty("Accept","application/json") }
    private fun authorize(c:HttpURLConnection){ val token=store.credential() ?: error("Enroll this TV with the local backend first.");c.setRequestProperty("Authorization","Bearer $token") }
    private fun read(c:HttpURLConnection):JSONObject { try { val status=c.responseCode;val stream=if(status in 200..299)c.inputStream else c.errorStream;val text=stream?.bufferedReader()?.use{it.readText()}.orEmpty();if(status !in 200..299) throw IllegalStateException(runCatching{JSONObject(text).optString("error")}.getOrNull().orEmpty().ifBlank{"Backend request failed ($status)."});return JSONObject(text) } finally { c.disconnect() } }
}
