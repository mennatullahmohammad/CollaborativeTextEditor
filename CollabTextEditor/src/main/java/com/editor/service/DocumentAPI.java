package com.editor.service;

import com.fasterxml.jackson.databind.JsonNode;
import retrofit2.Call;
import retrofit2.http.*;
import java.util.List;

public interface DocumentAPI {

    @POST("api/document/create")
    Call<String> createDocument(@Query("name") String name);

    @GET("api/document/{id}")
    Call<JsonNode> getDocumentById(@Path("id") String id);

    @GET("api/all")
    Call<JsonNode>getAllDocuments();

    @PUT("api/document/{id}/rename")
    Call<JsonNode> renameDocument(@Path("id") String id, @Query("name") String newName);

    @PUT("api/document/{id}/save")
    Call<JsonNode> saveDocument(@Path("id") String id, @Body String crdtState);

    @DELETE("api/document/{id}")
    Call<Void> deleteDocument(@Path("id") String id);

    @GET("api/document/{id}/export")
    Call<String> exportDocument(@Path("id") String id);

    @POST("api/document/{id}/import")
    Call<JsonNode> importDocument(@Path("id") String id, @Body String crdtState);
}