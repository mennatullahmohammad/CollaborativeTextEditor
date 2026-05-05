package com.editor.service;
import com.editor.crdt.BlockCRDT;
import com.editor.crdt.CRDTSerializer;
import com.fasterxml.jackson.databind.JsonNode;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;
import retrofit2.converter.scalars.ScalarsConverterFactory;
import java.io.IOException;

public class FileHandler {
    private static final String URL ="https://july-bronco-exciting.ngrok-free.dev/api/session/";
    private static final DocumentAPI API;
    private static final SessionAPI sAPI;

    static {
        Retrofit retrofit = new Retrofit.Builder().baseUrl(URL)
                .addConverterFactory(ScalarsConverterFactory.create())
                .addConverterFactory(JacksonConverterFactory.create()).build();
        API =retrofit.create(DocumentAPI.class);
        sAPI=retrofit.create(SessionAPI.class);
    }

    public static String createNewFile(String name) throws Exception {
        Response<String> response = API.createDocument(name).execute();
        if (response.isSuccessful()) {
            return response.body();
        } else {
            throw new Exception("Create Failed");
        }
    }

    public static BlockCRDT openFile(String id) throws Exception {
        Response<JsonNode> response = API.getDocumentById(id).execute();
        if (response.isSuccessful() && response.body() != null) {
            String state = response.body().get("crdtState").asText();
            return CRDTSerializer.deserialize(state);
        }
        throw new Exception("Load failed");
    }

    public static void saveFile(String id, BlockCRDT crdt) throws Exception {
        String jsonState = CRDTSerializer.serialize(crdt);
        Response<JsonNode> response = API.saveDocument(id, jsonState).execute();
        if (!response.isSuccessful()) {
            throw new Exception("Save failed");
        }
    }
    public static void deleteFile(String id) throws Exception {
        Response<Void> response = API.deleteDocument(id).execute();
        if (!response.isSuccessful()) {
            throw new Exception("Delete failed");
        }
    }
    public static void renameFile(String id, String newName) throws Exception {
        Response<JsonNode> response = API.renameDocument(id, newName).execute();
        if (!response.isSuccessful()) {
            throw new Exception("Rename failed");
        }
    }
    public static String exportFile(String id) throws Exception {
        Response<String> response = API.exportDocument(id).execute();
        return response.isSuccessful() ? response.body() : "";
    }
    public static void importFile(String id, String content) throws Exception {
        API.importDocument(id, content).execute();
    }
    public static SessionResponse createNewSession() throws Exception {
        Response<SessionResponse> response = sAPI.createSession().execute();
        return response.body();
    }

    public static SessionDocument joinByCode(String code) throws Exception {
        Response<SessionDocument> response = sAPI.joinSession(code).execute();
        if (response.isSuccessful()) return response.body();
        throw new Exception("Invalid Code");
    }
}