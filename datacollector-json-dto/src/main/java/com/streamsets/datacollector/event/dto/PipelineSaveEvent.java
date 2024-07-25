package com.streamsets.datacollector.event.dto;

import com.streamsets.datacollector.config.dto.PipelineConfigAndRules;
import com.streamsets.lib.security.acl.dto.Acl;

public class PipelineSaveEvent extends PipelineBaseEvent {
   private PipelineConfigAndRules pipelineConfigurationAndRules;
   private String description;
   private String offset;
   private int offsetProtocolVersion;
   private Acl acl;

   public PipelineConfigAndRules getPipelineConfigurationAndRules() {
      return this.pipelineConfigurationAndRules;
   }

   public void setPipelineConfigurationAndRules(PipelineConfigAndRules pipelineConfigurationAndRules) {
      this.pipelineConfigurationAndRules = pipelineConfigurationAndRules;
   }

   public int getOffsetProtocolVersion() {
      return this.offsetProtocolVersion;
   }

   public void setOffsetProtocolVersion(int offsetProtocolVersion) {
      this.offsetProtocolVersion = offsetProtocolVersion;
   }

   public void setDescription(String description) {
      this.description = description;
   }

   public String getDescription() {
      return this.description;
   }

   public String getOffset() {
      return this.offset;
   }

   public void setOffset(String offset) {
      this.offset = offset;
   }

   public Acl getAcl() {
      return this.acl;
   }

   public void setAcl(Acl acl) {
      this.acl = acl;
   }
}
