package com.streamsets.datacollector.store;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.Serializable;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class PipelineInfo implements Serializable {
   private String pipelineId;
   private String title;
   private String description;
   private Date created;
   private Date lastModified;
   private String creator;
   private String lastModifier;
   private String lastRev;
   private UUID uuid;
   private boolean valid;
   private Map metadata;
   private String sdcVersion;
   private String sdcId;

   @JsonCreator
   public PipelineInfo(@JsonProperty("pipelineId") String pipelineId, @JsonProperty("title") String title, @JsonProperty("description") String description, @JsonProperty("created") Date created, @JsonProperty("lastModified") Date lastModified, @JsonProperty("creator") String creator, @JsonProperty("lastModifier") String lastModifier, @JsonProperty("lastRev") String lastRev, @JsonProperty("uuid") UUID uuid, @JsonProperty("valid") boolean valid, @JsonProperty("metadata") Map metadata, @JsonProperty("sdcVersion") String sdcVersion, @JsonProperty("sdcId") String sdcId) {
      this.pipelineId = pipelineId;
      this.title = title;
      this.description = description;
      this.created = created;
      this.lastModified = lastModified;
      this.creator = creator;
      this.lastModifier = lastModifier;
      this.lastRev = lastRev;
      this.uuid = uuid;
      this.valid = valid;
      this.metadata = metadata;
      this.sdcVersion = sdcVersion;
      this.sdcId = sdcId;
   }

   public PipelineInfo(PipelineInfo pipelineInfo, String title, String description, Date lastModified, String lastModifier, String lastRev, UUID uuid, boolean valid, Map metadata, String sdcVersion, String sdcId) {
      this(pipelineInfo.getPipelineId(), title, description, pipelineInfo.getCreated(), lastModified, pipelineInfo.getCreator(), lastModifier, lastRev, uuid, valid, metadata, sdcVersion, sdcId);
   }

   public String getPipelineId() {
      return this.pipelineId;
   }

   public void setPipelineId(String pipelineId) {
      this.pipelineId = pipelineId;
   }

   public String getTitle() {
      return this.title;
   }

   public String getDescription() {
      return this.description;
   }

   public Date getCreated() {
      return this.created;
   }

   public Date getLastModified() {
      return this.lastModified;
   }

   public String getCreator() {
      return this.creator;
   }

   public String getLastModifier() {
      return this.lastModifier;
   }

   public String getLastRev() {
      return this.lastRev;
   }

   public UUID getUuid() {
      return this.uuid;
   }

   public boolean isValid() {
      return this.valid;
   }

   public Map getMetadata() {
      return this.metadata;
   }

   public String getSdcVersion() {
      return this.sdcVersion;
   }

   public String getSdcId() {
      return this.sdcId;
   }

   public void setSdcVersion(String sdcVersion) {
      this.sdcVersion = sdcVersion;
   }
}
