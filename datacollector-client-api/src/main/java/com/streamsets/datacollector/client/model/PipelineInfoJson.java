package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@ApiModel(
   description = ""
)
public class PipelineInfoJson {
   private String name = null;
   private String pipelineId = null;
   private String title = null;
   private String description = null;
   private Date created = null;
   private Date lastModified = null;
   private String creator = null;
   private String lastModifier = null;
   private String lastRev = null;
   private String uuid = null;
   private Boolean valid = null;
   private Map<String, Object> metadata = new HashMap<String, Object>();
   private String sdcVersion = null;
   private String sdcId = null;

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
   @JsonProperty("title")
   public String getTitle() {
      return this.title;
   }

   public void setTitle(String title) {
      this.title = title;
   }

   @ApiModelProperty("")
   @JsonProperty("description")
   public String getDescription() {
      return this.description;
   }

   public void setDescription(String description) {
      this.description = description;
   }

   @ApiModelProperty("")
   @JsonProperty("created")
   public Date getCreated() {
      return this.created;
   }

   public void setCreated(Date created) {
      this.created = created;
   }

   @ApiModelProperty("")
   @JsonProperty("lastModified")
   public Date getLastModified() {
      return this.lastModified;
   }

   public void setLastModified(Date lastModified) {
      this.lastModified = lastModified;
   }

   @ApiModelProperty("")
   @JsonProperty("creator")
   public String getCreator() {
      return this.creator;
   }

   public void setCreator(String creator) {
      this.creator = creator;
   }

   @ApiModelProperty("")
   @JsonProperty("lastModifier")
   public String getLastModifier() {
      return this.lastModifier;
   }

   public void setLastModifier(String lastModifier) {
      this.lastModifier = lastModifier;
   }

   @ApiModelProperty("")
   @JsonProperty("lastRev")
   public String getLastRev() {
      return this.lastRev;
   }

   public void setLastRev(String lastRev) {
      this.lastRev = lastRev;
   }

   @ApiModelProperty("")
   @JsonProperty("uuid")
   public String getUuid() {
      return this.uuid;
   }

   public void setUuid(String uuid) {
      this.uuid = uuid;
   }

   @ApiModelProperty("")
   @JsonProperty("valid")
   public Boolean getValid() {
      return this.valid;
   }

   public void setValid(Boolean valid) {
      this.valid = valid;
   }

   @ApiModelProperty("")
   @JsonProperty("metadata")
   public Map<String, Object> getMetadata() {
      return this.metadata;
   }

   public void setMetadata(Map<String, Object> metadata) {
      this.metadata = metadata;
   }

   @ApiModelProperty("")
   @JsonProperty("sdcVersion")
   public String getSdcVersion() {
      return this.sdcVersion;
   }

   public void setSdcVersion(String sdcVersion) {
      this.sdcVersion = sdcVersion;
   }

   @ApiModelProperty("")
   @JsonProperty("sdcId")
   public String getSdcId() {
      return this.sdcId;
   }

   public void setSdcId(String sdcId) {
      this.sdcId = sdcId;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class PipelineInfoJson {\n");
      sb.append("    name: ").append(StringUtil.toIndentedString(this.name)).append("\n");
      sb.append("    description: ").append(StringUtil.toIndentedString(this.description)).append("\n");
      sb.append("    created: ").append(StringUtil.toIndentedString(this.created)).append("\n");
      sb.append("    lastModified: ").append(StringUtil.toIndentedString(this.lastModified)).append("\n");
      sb.append("    creator: ").append(StringUtil.toIndentedString(this.creator)).append("\n");
      sb.append("    lastModifier: ").append(StringUtil.toIndentedString(this.lastModifier)).append("\n");
      sb.append("    lastRev: ").append(StringUtil.toIndentedString(this.lastRev)).append("\n");
      sb.append("    uuid: ").append(StringUtil.toIndentedString(this.uuid)).append("\n");
      sb.append("    valid: ").append(StringUtil.toIndentedString(this.valid)).append("\n");
      sb.append("    metadata: ").append(StringUtil.toIndentedString(this.metadata)).append("\n");
      sb.append("    sdcVersion: ").append(StringUtil.toIndentedString(this.sdcVersion)).append("\n");
      sb.append("    sdcId: ").append(StringUtil.toIndentedString(this.sdcId)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
