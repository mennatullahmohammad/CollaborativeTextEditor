package com.editor.service;

import com.fasterxml.jackson.databind.JsonNode;
import retrofit2.Call;
import retrofit2.http.*;
import java.util.List;

public interface SessionAPI {

    @POST("api/session/create")
    Call<SessionResponse> createSession();

    @GET("api/session/{code}/join")
    Call<SessionDocument> joinSession(@Path("code") String code);
}
