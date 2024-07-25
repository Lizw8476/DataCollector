package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.store.PipelineRevInfo;
import java.util.Date;

public class PipelineRevInfoJson {
   private final PipelineRevInfo pipelineRevInfo;

   public PipelineRevInfoJson(PipelineRevInfo pipelineRevInfo) {
      this.pipelineRevInfo = pipelineRevInfo;
   }

   @JsonCreator
   public PipelineRevInfoJson(@JsonProperty("date") Date date, @JsonProperty("user") String user, @JsonProperty("rev") String rev, @JsonProperty("tag") String tag, @JsonProperty("description") String description, @JsonProperty("valid") boolean valid) {
      this.pipelineRevInfo = new PipelineRevInfo(date, user, rev, tag, description, valid);
   }

   public Date getDate() {
      return this.pipelineRevInfo.getDate();
   }

   public String getUser() {
      return this.pipelineRevInfo.getUser();
   }

   public String getRev() {
      return this.pipelineRevInfo.getRev();
   }

   public String getTag() {
      return this.pipelineRevInfo.getTag();
   }

   public String getDescription() {
      return this.pipelineRevInfo.getDescription();
   }

   public boolean isValid() {
      return this.pipelineRevInfo.isValid();
   }

   @JsonIgnore
   public PipelineRevInfo getPipelineRevInfo() {
      return this.pipelineRevInfo;
   }
}
