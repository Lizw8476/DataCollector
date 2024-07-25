package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class SnapshotInfoJson {
   private String user = null;
   private String id = null;
   private String label = null;
   private String name = null;
   private String rev = null;
   private Long timeStamp = null;
   private Boolean inProgress = null;
   private Boolean failureSnapshot = null;

   @ApiModelProperty("")
   @JsonProperty("user")
   public String getUser() {
      return this.user;
   }

   public void setUser(String user) {
      this.user = user;
   }

   @ApiModelProperty("")
   @JsonProperty("id")
   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   @ApiModelProperty("")
   @JsonProperty("label")
   public String getLabel() {
      return this.id;
   }

   public void setLabel(String label) {
      this.label = label;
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
   @JsonProperty("rev")
   public String getRev() {
      return this.rev;
   }

   public void setRev(String rev) {
      this.rev = rev;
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
   @JsonProperty("inProgress")
   public Boolean getInProgress() {
      return this.inProgress;
   }

   public void setInProgress(Boolean inProgress) {
      this.inProgress = inProgress;
   }

   @ApiModelProperty("")
   @JsonProperty("failureSnapshot")
   public Boolean getFailureSnapshot() {
      return this.failureSnapshot;
   }

   public void setFailureSnapshot(Boolean failureSnapshot) {
      this.failureSnapshot = failureSnapshot;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class SnapshotInfoJson {\n");
      sb.append("    user: ").append(StringUtil.toIndentedString(this.user)).append("\n");
      sb.append("    id: ").append(StringUtil.toIndentedString(this.id)).append("\n");
      sb.append("    label: ").append(StringUtil.toIndentedString(this.label)).append("\n");
      sb.append("    name: ").append(StringUtil.toIndentedString(this.name)).append("\n");
      sb.append("    rev: ").append(StringUtil.toIndentedString(this.rev)).append("\n");
      sb.append("    timeStamp: ").append(StringUtil.toIndentedString(this.timeStamp)).append("\n");
      sb.append("    inProgress: ").append(StringUtil.toIndentedString(this.inProgress)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
