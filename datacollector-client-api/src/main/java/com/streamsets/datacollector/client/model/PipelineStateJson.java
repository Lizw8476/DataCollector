package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.HashMap;
import java.util.Map;

@ApiModel(
   description = ""
)
public class PipelineStateJson {
   private String user = null;
   private String name = null;
   private String pipelineId = null;
   private String rev = null;
   private StatusEnum status = null;
   private String message = null;
   private Long timeStamp = null;
   private Map<String, Object> attributes = new HashMap<String, Object>();
   private ExecutionModeEnum executionMode = null;
   private String metrics = null;
   private Integer retryAttempt = null;
   private Long nextRetryTimeStamp = null;

   @ApiModelProperty("")
   @JsonProperty("user")
   public String getUser() {
      return this.user;
   }

   public void setUser(String user) {
      this.user = user;
   }

   @ApiModelProperty("")
   @JsonProperty("name")
   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   @ApiModelProperty("")
   @JsonProperty("pipelineId")
   public String getPipelineId() {
      return this.pipelineId;
   }

   public void setPipelineId(String pipelineId) {
      this.pipelineId = pipelineId;
   }

   @ApiModelProperty("")
   @JsonProperty("rev")
   public String getRev() {
      return this.rev;
   }

   public void setRev(String rev) {
      this.rev = rev;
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
   @JsonProperty("message")
   public String getMessage() {
      return this.message;
   }

   public void setMessage(String message) {
      this.message = message;
   }

   @ApiModelProperty("")
   @JsonProperty("timeStamp")
   public Long getTimeStamp() {
      return this.timeStamp;
   }

   public void setTimeStamp(Long timeStamp) {
      this.timeStamp = timeStamp;
   }

   @ApiModelProperty("")
   @JsonProperty("attributes")
   public Map<String, Object> getAttributes() {
      return this.attributes;
   }

   public void setAttributes(Map<String, Object> attributes) {
      this.attributes = attributes;
   }

   @ApiModelProperty("")
   @JsonProperty("executionMode")
   public ExecutionModeEnum getExecutionMode() {
      return this.executionMode;
   }

   public void setExecutionMode(ExecutionModeEnum executionMode) {
      this.executionMode = executionMode;
   }

   @ApiModelProperty("")
   @JsonProperty("metrics")
   public String getMetrics() {
      return this.metrics;
   }

   public void setMetrics(String metrics) {
      this.metrics = metrics;
   }

   @ApiModelProperty("")
   @JsonProperty("retryAttempt")
   public Integer getRetryAttempt() {
      return this.retryAttempt;
   }

   public void setRetryAttempt(Integer retryAttempt) {
      this.retryAttempt = retryAttempt;
   }

   @ApiModelProperty("")
   @JsonProperty("nextRetryTimeStamp")
   public Long getNextRetryTimeStamp() {
      return this.nextRetryTimeStamp;
   }

   public void setNextRetryTimeStamp(Long nextRetryTimeStamp) {
      this.nextRetryTimeStamp = nextRetryTimeStamp;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class PipelineStateJson {\n");
      sb.append("    user: ").append(StringUtil.toIndentedString(this.user)).append("\n");
      sb.append("    name: ").append(StringUtil.toIndentedString(this.name)).append("\n");
      sb.append("    rev: ").append(StringUtil.toIndentedString(this.rev)).append("\n");
      sb.append("    status: ").append(StringUtil.toIndentedString(this.status)).append("\n");
      sb.append("    message: ").append(StringUtil.toIndentedString(this.message)).append("\n");
      sb.append("    timeStamp: ").append(StringUtil.toIndentedString(this.timeStamp)).append("\n");
      sb.append("    attributes: ").append(StringUtil.toIndentedString(this.attributes)).append("\n");
      sb.append("    executionMode: ").append(StringUtil.toIndentedString(this.executionMode)).append("\n");
      sb.append("    metrics: ").append(StringUtil.toIndentedString(this.metrics)).append("\n");
      sb.append("    retryAttempt: ").append(StringUtil.toIndentedString(this.retryAttempt)).append("\n");
      sb.append("    nextRetryTimeStamp: ").append(StringUtil.toIndentedString(this.nextRetryTimeStamp)).append("\n");
      sb.append("}");
      return sb.toString();
   }

   public static enum StatusEnum {
      EDITED("EDITED"),
      STARTING("STARTING"),
      STARTING_ERROR("STARTING_ERROR"),
      START_ERROR("START_ERROR"),
      RUNNING("RUNNING"),
      RUNNING_ERROR("RUNNING_ERROR"),
      RUN_ERROR("RUN_ERROR"),
      FINISHING("FINISHING"),
      FINISHED("FINISHED"),
      RETRY("RETRY"),
      KILLED("KILLED"),
      STOPPING("STOPPING"),
      STOPPED("STOPPED"),
      STOPPING_ERROR("STOPPING_ERROR"),
      STOP_ERROR("STOP_ERROR"),
      DISCONNECTING("DISCONNECTING"),
      DISCONNECTED("DISCONNECTED"),
      CONNECTING("CONNECTING"),
      CONNECT_ERROR("CONNECT_ERROR"),
      DELETED("DELETED");

      private final String value;

      private StatusEnum(String value) {
         this.value = value;
      }

      public String toString() {
         return this.value;
      }

      // $FF: synthetic method
      private static StatusEnum[] $values() {
         return new StatusEnum[]{EDITED, STARTING, STARTING_ERROR, START_ERROR, RUNNING, RUNNING_ERROR, RUN_ERROR, FINISHING, FINISHED, RETRY, KILLED, STOPPING, STOPPED, STOPPING_ERROR, STOP_ERROR, DISCONNECTING, DISCONNECTED, CONNECTING, CONNECT_ERROR, DELETED};
      }
   }

   public static enum ExecutionModeEnum {
      STANDALONE("STANDALONE"),
      CLUSTER_BATCH("CLUSTER_BATCH"),
      CLUSTER_YARN_STREAMING("CLUSTER_YARN_STREAMING"),
      CLUSTER_MESOS_STREAMING("CLUSTER_MESOS_STREAMING"),
      SLAVE("SLAVE"),
      EDGE("EDGE"),
      EMR_BATCH("EMR_BATCH"),
      BATCH("BATCH"),
      STREAMING("STREAMING"),
      SNOWPARK("SNOWFLAKE");

      private final String value;

      private ExecutionModeEnum(String value) {
         this.value = value;
      }

      public String toString() {
         return this.value;
      }

      // $FF: synthetic method
      private static ExecutionModeEnum[] $values() {
         return new ExecutionModeEnum[]{STANDALONE, CLUSTER_BATCH, CLUSTER_YARN_STREAMING, CLUSTER_MESOS_STREAMING, SLAVE, EDGE, EMR_BATCH, BATCH, STREAMING, SNOWPARK};
      }
   }
}
