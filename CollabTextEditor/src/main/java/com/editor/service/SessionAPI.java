package com.editor.service;

import com.fasterxml.jackson.databind.JsonNode;
import retrofit2.Call;
import retrofit2.http.*;
import java.util.List;

public interface SessionAPI {

    @POST("api/session/create")
    Call<SessionResponse> createSession();

    // Matches @GetMapping("/api/session/{code}/join")
    @GET("api/session/{code}/join")
    Call<SessionDocument> joinSession(@Path("code") String code);
}

// These are the "Data Objects" that hold the info Menna sends back
class SessionResponse {
    public String[] codes;
    public String documentId;
}

class SessionDocument {
    //private String id;
    private String editorCode;
    private String viewerCode;
    private String documentId;
}