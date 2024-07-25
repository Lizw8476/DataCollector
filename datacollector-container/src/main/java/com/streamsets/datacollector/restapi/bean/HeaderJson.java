package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.record.HeaderImpl;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Map;

public class HeaderJson {
   private final HeaderImpl header;

   @JsonCreator
   public HeaderJson(@JsonProperty("stageCreator") String stageCreator, @JsonProperty("sourceId") String sourceId, @JsonProperty("stagesPath") String stagesPath, @JsonProperty("trackingId") String trackingId, @JsonProperty("previousTrackingId") String previousTrackingId, @JsonProperty("raw") byte[] raw, @JsonProperty("rawMimeType") String rawMimeType, @JsonProperty("errorDataCollectorId") String errorDataCollectorId, @JsonProperty("errorPipelineName") String errorPipelineName, @JsonProperty("errorStage") String errorStage, @JsonProperty("errorStageLabel") String errorStageLabel, @JsonProperty("errorCode") String errorCode, @JsonProperty("errorMessage") String errorMessage, @JsonProperty("humanReadableMessage") String humanReadableMessage, @JsonProperty("technicalMessage") String technicalMessage, @JsonProperty("remediationSteps") String remediationSteps, @JsonProperty("errorTimestamp") long errorTimestamp, @JsonProperty("errorStackTrace") String errorStackTrace, @JsonProperty("errorJobId") String errorJobId, @JsonProperty("errorJobName") String errorJobName, @JsonProperty("values") Map<String, Object> map) {
      this.header = new HeaderImpl(stageCreator, sourceId, stagesPath, trackingId, previousTrackingId, raw, rawMimeType, errorDataCollectorId, errorPipelineName, errorStage, errorStageLabel, errorCode, errorMessage, humanReadableMessage, technicalMessage, remediationSteps, errorTimestamp, errorStackTrace, map, errorJobId, errorJobName);
   }

   public HeaderJson(HeaderImpl header) {
      Utils.checkNotNull(header, "header");
      this.header = header;
   }

   public String getStageCreator() {
      return this.header.getStageCreator();
   }

   public String getSourceId() {
      return this.header.getSourceId();
   }

   public String getTrackingId() {
      return this.header.getTrackingId();
   }

   public String getPreviousTrackingId() {
      return this.header.getPreviousTrackingId();
   }

   public String getStagesPath() {
      return this.header.getStagesPath();
   }

   public byte[] getRaw() {
      return this.header.getRaw();
   }

   public String getRawMimeType() {
      return this.header.getRawMimeType();
   }

   public String getErrorDataCollectorId() {
      return this.header.getErrorDataCollectorId();
   }

   public String getErrorPipelineName() {
      return this.header.getErrorPipelineName();
   }

   public String getErrorCode() {
      return this.header.getErrorCode();
   }

   public String getErrorMessage() {
      return this.header.getErrorMessage();
   }

   public String getErrorStage() {
      return this.header.getErrorStage();
   }

   public String getErrorJobId() {
      return this.header.getErrorJobId();
   }

   public String getErrorJobName() {
      return this.header.getErrorJobName();
   }

   public String getErrorStageLabel() {
      return this.header.getErrorStageLabel();
   }

   public long getErrorTimestamp() {
      return this.header.getErrorTimestamp();
   }

   public String getErrorStackTrace() {
      return this.header.getErrorStackTrace();
   }

   public Map getValues() {
      return this.header.getValues();
   }

   public String getRemediationSteps() {
      return this.header.getRemediationSteps();
   }

   public String getHumanReadableMessage() {
      return this.header.getHumanReadableMessage();
   }

   public String getTechnicalMessage() {
      return this.header.getTechnicalMessage();
   }

   @JsonIgnore
   public HeaderImpl getHeader() {
      return this.header;
   }
}
