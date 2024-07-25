package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class PipelineInfoJson {
   private final PipelineInfo pipelineInfo;

   @JsonCreator
   public PipelineInfoJson(
           @JsonProperty("pipelineId") String pipelineId,
           @JsonProperty("title") String title,
           @JsonProperty("description") String description,
           @JsonProperty("created") Date created,
           @JsonProperty("lastModified") Date lastModified,
           @JsonProperty("creator") String creator,
           @JsonProperty("lastModifier") String lastModifier,
           @JsonProperty("lastRev") String lastRev,
           @JsonProperty("uuid") UUID uuid,
           @JsonProperty("valid") boolean valid,
           @JsonProperty("metadata") Map<String, Object> metadata,
           @JsonProperty("name") String name,
           @JsonProperty("sdcVersion") String sdcVersion,
           @JsonProperty("sdcId") String sdcId) {
      if (pipelineId == null) {
         pipelineId = name;
      }

      this.pipelineInfo = new PipelineInfo(pipelineId, title, description, created, lastModified, creator, lastModifier, lastRev, uuid, valid, metadata, sdcVersion, sdcId);
   }

   public PipelineInfoJson(PipelineInfo pipelineInfo) {
      Utils.checkNotNull(pipelineInfo, "pipelineInfo");
      this.pipelineInfo = pipelineInfo;
   }

   /** @deprecated */
   @Deprecated
   public String getName() {
      return this.pipelineInfo.getPipelineId();
   }

   public String getPipelineId() {
      return this.pipelineInfo.getPipelineId();
   }

   public String getTitle() {
      return this.pipelineInfo.getTitle() == null ? this.pipelineInfo.getPipelineId() : this.pipelineInfo.getTitle();
   }

   public String getDescription() {
      return this.pipelineInfo.getDescription();
   }

   public Date getCreated() {
      return this.pipelineInfo.getCreated();
   }

   public Date getLastModified() {
      return this.pipelineInfo.getLastModified();
   }

   public String getCreator() {
      return this.pipelineInfo.getCreator();
   }

   public String getLastModifier() {
      return this.pipelineInfo.getLastModifier();
   }

   public String getLastRev() {
      return this.pipelineInfo.getLastRev();
   }

   public UUID getUuid() {
      return this.pipelineInfo.getUuid();
   }

   public boolean isValid() {
      return this.pipelineInfo.isValid();
   }

   public Map getMetadata() {
      return this.pipelineInfo.getMetadata();
   }

   public String getSdcVersion() {
      return this.pipelineInfo.getSdcVersion();
   }

   public String getSdcId() {
      return this.pipelineInfo.getSdcId();
   }

   @JsonIgnore
   public PipelineInfo getPipelineInfo() {
      return this.pipelineInfo;
   }
}
