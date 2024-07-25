package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class MultiStatusResponseJson<T> {
   private final List<T> successEntities;
   private final List<String> errorMessages;

   @JsonCreator
   public MultiStatusResponseJson(@JsonProperty("successEntities") List<T> successEntities, @JsonProperty("errorMessages") List<String> errorMessages) {
      this.successEntities = successEntities;
      this.errorMessages = errorMessages;
   }

   public final List<T> getSuccessEntities() {
      return this.successEntities;
   }

   public final List<String> getErrorMessages() {
      return this.errorMessages;
   }
}
