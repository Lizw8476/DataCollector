package com.streamsets.datacollector.client;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.File;
import java.io.IOException;
import javax.ws.rs.core.MultivaluedMap;

public class JSON {
   private ObjectMapper mapper = new ObjectMapper();

   public JSON() {
      this.mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
      this.mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
      this.mapper.enable(SerializationFeature.WRITE_ENUMS_USING_TO_STRING);
      this.mapper.enable(DeserializationFeature.READ_ENUMS_USING_TO_STRING);
   }

   public String serialize(Object obj) throws ApiException {
      try {
         return obj != null ? this.mapper.writeValueAsString(obj) : null;
      } catch (Exception var3) {
         throw new ApiException(400, var3.getMessage());
      }
   }

   public <T> T deserialize(String body, TypeRef returnType) throws ApiException {
      JavaType javaType = this.mapper.constructType(returnType.getType());

      try {
         return this.mapper.readValue(body, javaType);
      } catch (IOException var5) {
         if (returnType.getType().equals(String.class)) {
            return (T)body;
         } else {
            throw new ApiException(500, var5.getMessage(), null, body);
         }
      }
   }

   public <T> T deserialize(File file, TypeRef returnType) throws ApiException {
      JavaType javaType = this.mapper.constructType(returnType.getType());

      try {
         return this.mapper.readValue(file, javaType);
      } catch (IOException var5) {
         throw new ApiException(500, var5.getMessage(), null, "File to read file");
      }
   }

   public ObjectMapper getMapper() {
      return this.mapper;
   }
}
