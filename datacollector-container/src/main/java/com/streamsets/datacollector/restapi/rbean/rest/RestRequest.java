package com.streamsets.datacollector.restapi.rbean.rest;

import com.fasterxml.jackson.core.type.TypeReference;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import org.jetbrains.annotations.NotNull;

public class RestRequest<T> {
   public static final String ENVELOPE_VERSION = "1";
   private String envelopeVersion = "1";
   private T data;

   public String getEnvelopeVersion() {
      return this.envelopeVersion;
   }

   public RestRequest<T> setEnvelopeVersion(String envelopeVersion) {
      this.envelopeVersion = envelopeVersion;
      return this;
   }

   public T getData() {
      return this.data;
   }

   public RestRequest<T> setData(T data) {
      this.data = data;
      return this;
   }

   public String toString() {
      return "RestRequest{version='" + this.envelopeVersion + '\'' + ", data=" + this.data + '}';
   }

//   public static RestRequest getRequest(@NotNull String restRequest, TypeReference typeReference) throws IOException {
//      RestRequest request = (RestRequest)ObjectMapperFactory.get().readValue(restRequest, typeReference);
//      Utils.checkArgument(request != null, "There is no RestRequest payload");
//      Utils.checkArgument(request.getData() != null, "RestRequest does not contain any data");
//      return request;
//   }

   public static <T> RestRequest<T> getRequest(@NotNull String restRequest, TypeReference<RestRequest<T>> typeReference) throws IOException {
      RestRequest<T> request = ObjectMapperFactory.get().readValue(restRequest, typeReference);
      Utils.checkArgument(request != null, "There is no RestRequest payload");
      Utils.checkArgument(request.getData() != null, "RestRequest does not contain any data");
      return request;
   }
}
