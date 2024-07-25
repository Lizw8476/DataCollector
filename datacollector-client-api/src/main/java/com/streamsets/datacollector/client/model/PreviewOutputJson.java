package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.ArrayList;
import java.util.List;

@ApiModel(
   description = ""
)
public class PreviewOutputJson {
   private String message = null;
   private StatusEnum status = null;
   private IssuesJson issues = null;
   private List<List<StageOutputJson>> batchesOutput = new ArrayList<List<StageOutputJson>>();

   @ApiModelProperty("")
   @JsonProperty("message")
   public String getMessage() {
      return this.message;
   }

   public void setMessage(String message) {
      this.message = message;
   }

   @ApiModelProperty("")
   @JsonProperty("status")
   public StatusEnum getStatus() {
      return this.status;
   }

   public void setStatus(StatusEnum status) {
      this.status = status;
   }

   @ApiModelProperty("")
   @JsonProperty("issues")
   public IssuesJson getIssues() {
      return this.issues;
   }

   public void setIssues(IssuesJson issues) {
      this.issues = issues;
   }

   @ApiModelProperty("")
   @JsonProperty("batchesOutput")
   public List<List<StageOutputJson>> getBatchesOutput() {
      return this.batchesOutput;
   }

   public void setBatchesOutput(List<List<StageOutputJson>> batchesOutput) {
      this.batchesOutput = batchesOutput;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class PreviewOutputJson {\n");
      sb.append("    message: ").append(StringUtil.toIndentedString(this.message)).append("\n");
      sb.append("    status: ").append(StringUtil.toIndentedString(this.status)).append("\n");
      sb.append("    issues: ").append(StringUtil.toIndentedString(this.issues)).append("\n");
      sb.append("    batchesOutput: ").append(StringUtil.toIndentedString(this.batchesOutput)).append("\n");
      sb.append("}");
      return sb.toString();
   }

   public static enum StatusEnum {
      VALIDATING("VALIDATING"),
      VALID("VALID"),
      INVALID("INVALID"),
      VALIDATION_ERROR("VALIDATION_ERROR"),
      STARTING("STARTING"),
      START_ERROR("START_ERROR"),
      RUNNING("RUNNING"),
      RUN_ERROR("RUN_ERROR"),
      FINISHING("FINISHING"),
      FINISHED("FINISHED"),
      CANCELLING("CANCELLING"),
      CANCELLED("CANCELLED"),
      TIMING_OUT("TIMING_OUT"),
      TIMED_OUT("TIMED_OUT");

      private String value;

      private StatusEnum(String value) {
         this.value = value;
      }

      public String toString() {
         return this.value;
      }

      // $FF: synthetic method
      private static StatusEnum[] $values() {
         return new StatusEnum[]{VALIDATING, VALID, INVALID, VALIDATION_ERROR, STARTING, START_ERROR, RUNNING, RUN_ERROR, FINISHING, FINISHED, CANCELLING, CANCELLED, TIMING_OUT, TIMED_OUT};
      }
   }
}
