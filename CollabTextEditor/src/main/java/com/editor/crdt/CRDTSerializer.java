package com.editor.crdt;
import java.util.HashMap;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
public class CRDTSerializer {
    private static final ObjectMapper mapper = new ObjectMapper();
    public static String serialize(BlockCRDT crdt)  throws Exception {
        return mapper.writeValueAsString(crdt);
    }
    public static BlockCRDT deserialize(String json)  throws Exception {
        return mapper.readValue(json, BlockCRDT.class);
    }
}
