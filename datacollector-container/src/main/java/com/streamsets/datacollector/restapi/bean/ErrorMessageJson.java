package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class ErrorMessageJson {
   private final ErrorMessage errorMessage;

   @JsonCreator
   public ErrorMessageJson(@JsonProperty("errorCode") String errorCode, @JsonProperty("timestamp") long timestamp, @JsonProperty("nonLocalized") String nonLocalized, @JsonProperty("localized") String localized, @JsonProperty("humanReadableMessage") String humanReadableMessage, @JsonProperty("technicalMessage") String technicalMessage, @JsonProperty("remediationSteps") String remediationSteps, @JsonProperty("errorStackTrace") String errorStackTrace, @JsonProperty("antennaDoctorMessages") List<AntennaDoctorMessageJson> antennaDoctorMessages) {
      this.errorMessage = new ErrorMessage(errorCode, nonLocalized, timestamp);
   }

   public ErrorMessageJson(ErrorMessage errorMessage) {
      Utils.checkNotNull(errorMessage, "errorMessage");
      this.errorMessage = errorMessage;
   }

   public String getErrorCode() {
      return this.errorMessage.getErrorCode();
   }

   public long getTimestamp() {
      return this.errorMessage.getTimestamp();
   }

   public String getNonLocalized() {
      return this.errorMessage.getNonLocalized();
   }

   public String getLocalized() {
      return this.errorMessage.getLocalized();
   }

   public String getErrorStackTrace() {
      return this.errorMessage.getErrorStackTrace();
   }

   public String getRemediationSteps() {
      return this.errorMessage.getRemediationSteps();
   }

   public String getHumanReadableMessage() {
      return this.errorMessage.getHumanReadableMessage();
   }

   public String getTechnicalMessage() {
      return this.errorMessage.getTechnicalMessage();
   }

   public List getAntennaDoctorMessages() {
      return BeanHelper.wrapAntennaDoctorMessages(this.errorMessage.getAntennaDoctorMessages());
   }

   @JsonIgnore
   public ErrorMessage getErrorMessage() {
      return this.errorMessage;
   }
}
