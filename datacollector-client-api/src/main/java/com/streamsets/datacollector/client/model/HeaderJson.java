package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ApiModel(
   description = ""
)
public class HeaderJson {
   private String stageCreator = null;
   private String sourceId = null;
   private String stagesPath = null;
   private String trackingId = null;
   private String previousTrackingId = null;
   private List<String> raw = new ArrayList();
   private String rawMimeType = null;
   private String errorDataCollectorId = null;
   private String errorPipelineName = null;
   private String errorStage = null;
   private String errorCode = null;
   private String errorMessage = null;
   private Long errorTimestamp = null;
   private Map<String, String> values = new HashMap();

   @ApiModelProperty("")
   @JsonProperty("stageCreator")
   public String getStageCreator() {
      return this.stageCreator;
   }

   public void setStageCreator(String stageCreator) {
      this.stageCreator = stageCreator;
   }

   @ApiModelProperty("")
   @JsonProperty("sourceId")
   public String getSourceId() {
      return this.sourceId;
   }

   public void setSourceId(String sourceId) {
      this.sourceId = sourceId;
   }

   @ApiModelProperty("")
   @JsonProperty("stagesPath")
   public String getStagesPath() {
      return this.stagesPath;
   }

   public void setStagesPath(String stagesPath) {
      this.stagesPath = stagesPath;
   }

   @ApiModelProperty("")
   @JsonProperty("trackingId")
   public String getTrackingId() {
      return this.trackingId;
   }

   public void setTrackingId(String trackingId) {
      this.trackingId = trackingId;
   }

   @ApiModelProperty("")
   @JsonProperty("previousTrackingId")
   public String getPreviousTrackingId() {
      return this.previousTrackingId;
   }

   public void setPreviousTrackingId(String previousTrackingId) {
      this.previousTrackingId = previousTrackingId;
   }

   @ApiModelProperty("")
   @JsonProperty("raw")
   public List getRaw() {
      return this.raw;
   }

   public void setRaw(List raw) {
      this.raw = raw;
   }

   @ApiModelProperty("")
   @JsonProperty("rawMimeType")
   public String getRawMimeType() {
      return this.rawMimeType;
   }

   public void setRawMimeType(String rawMimeType) {
      this.rawMimeType = rawMimeType;
   }

   @ApiModelProperty("")
   @JsonProperty("errorDataCollectorId")
   public String getErrorDataCollectorId() {
      return this.errorDataCollectorId;
   }

   public void setErrorDataCollectorId(String errorDataCollectorId) {
      this.errorDataCollectorId = errorDataCollectorId;
   }

   @ApiModelProperty("")
   @JsonProperty("errorPipelineName")
   public String getErrorPipelineName() {
      return this.errorPipelineName;
   }

   public void setErrorPipelineName(String errorPipelineName) {
      this.errorPipelineName = errorPipelineName;
   }

   @ApiModelProperty("")
   @JsonProperty("errorStage")
   public String getErrorStage() {
      return this.errorStage;
   }

   public void setErrorStage(String errorStage) {
      this.errorStage = errorStage;
   }

   @ApiModelProperty("")
   @JsonProperty("errorCode")
   public String getErrorCode() {
      return this.errorCode;
   }

   public void setErrorCode(String errorCode) {
      this.errorCode = errorCode;
   }

   @ApiModelProperty("")
   @JsonProperty("errorMessage")
   public String getErrorMessage() {
      return this.errorMessage;
   }

   public void setErrorMessage(String errorMessage) {
      this.errorMessage = errorMessage;
   }

   @ApiModelProperty("")
   @JsonProperty("errorTimestamp")
   public Long getErrorTimestamp() {
      return this.errorTimestamp;
   }

   public void setErrorTimestamp(Long errorTimestamp) {
      this.errorTimestamp = errorTimestamp;
   }

   @ApiModelProperty("")
   @JsonProperty("values")
   public Map<String, String> getValues() {
      return this.values;
   }

   public void setValues(Map<String, String> values) {
      this.values = values;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class HeaderJson {\n");
      sb.append("    stageCreator: ").append(StringUtil.toIndentedString(this.stageCreator)).append("\n");
      sb.append("    sourceId: ").append(StringUtil.toIndentedString(this.sourceId)).append("\n");
      sb.append("    stagesPath: ").append(StringUtil.toIndentedString(this.stagesPath)).append("\n");
      sb.append("    trackingId: ").append(StringUtil.toIndentedString(this.trackingId)).append("\n");
      sb.append("    previousTrackingId: ").append(StringUtil.toIndentedString(this.previousTrackingId)).append("\n");
      sb.append("    raw: ").append(StringUtil.toIndentedString(this.raw)).append("\n");
      sb.append("    rawMimeType: ").append(StringUtil.toIndentedString(this.rawMimeType)).append("\n");
      sb.append("    errorDataCollectorId: ").append(StringUtil.toIndentedString(this.errorDataCollectorId)).append("\n");
      sb.append("    errorPipelineName: ").append(StringUtil.toIndentedString(this.errorPipelineName)).append("\n");
      sb.append("    errorStage: ").append(StringUtil.toIndentedString(this.errorStage)).append("\n");
      sb.append("    errorCode: ").append(StringUtil.toIndentedString(this.errorCode)).append("\n");
      sb.append("    errorMessage: ").append(StringUtil.toIndentedString(this.errorMessage)).append("\n");
      sb.append("    errorTimestamp: ").append(StringUtil.toIndentedString(this.errorTimestamp)).append("\n");
      sb.append("    values: ").append(StringUtil.toIndentedString(this.values)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
