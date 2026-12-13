package com.techdaily.app.data.remote;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;

/** Retrofit contract for the versioned TechDaily REST API. */
public interface ApiService {

    @POST("auth/register")
    Call<ApiDtos.AuthResponse> register(@Body ApiDtos.RegisterRequest request);

    @POST("auth/login")
    Call<ApiDtos.AuthResponse> login(@Body ApiDtos.LoginRequest request);

    @POST("auth/refresh")
    Call<ApiDtos.AuthResponse> refresh(@Body ApiDtos.RefreshRequest request);

    @POST("auth/logout")
    Call<Void> logout(@Body ApiDtos.RefreshRequest request);

    @GET("auth/me")
    Call<ApiDtos.UserResponse> me();

    @PATCH("users/me")
    Call<ApiDtos.UserResponse> updateProfile(@Body ApiDtos.UpdateProfileRequest request);

    @GET("users/me/preferences")
    Call<ApiDtos.PreferencesResponse> getPreferences();

    @PUT("users/me/preferences")
    Call<ApiDtos.PreferencesResponse> updatePreferences(@Body ApiDtos.UpdatePreferencesRequest request);

    @GET("programming-languages")
    Call<ApiDtos.LanguagesResponse> getLanguages();
}
