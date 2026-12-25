package uz.farzandim.parent.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import uz.farzandim.parent.data.model.CheckUsernameResponse
import uz.farzandim.parent.data.model.PublicGameAuthResponse
import uz.farzandim.parent.data.model.PublicGameLoginRequest
import uz.farzandim.parent.data.model.PublicGameRegisterRequest

interface GamesApiService {

    @GET("api/games/public/check-username")
    suspend fun checkPublicUsername(
        @Query("username") username: String
    ): Response<CheckUsernameResponse>

    @POST("api/games/public/register")
    suspend fun registerPublicPlayer(
        @Body request: PublicGameRegisterRequest
    ): Response<PublicGameAuthResponse>

    @POST("api/games/public/login")
    suspend fun loginPublicPlayer(
        @Body request: PublicGameLoginRequest
    ): Response<PublicGameAuthResponse>
}
