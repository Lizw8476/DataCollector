package com.streamsets.datacollector.event.json;

import com.streamsets.datacollector.config.json.PipelineConfigAndRulesJson;
import com.streamsets.lib.security.acl.json.AclJson;

public class PipelineSaveEventJson extends PipelineBaseEventJson {
   private PipelineConfigAndRulesJson pipelineConfigurationAndRules;
   private String description;
   private String user;
   private String offset;
   private int offsetProtocolVersion;
   private AclJson acl;

   public PipelineConfigAndRulesJson getPipelineConfigurationAndRules() {
      return this.pipelineConfigurationAndRules;
   }

   public void setPipelineConfigurationAndRules(PipelineConfigAndRulesJson pipelineConfigurationAndRules) {
      this.pipelineConfigurationAndRules = pipelineConfigurationAndRules;
   }

   public String getDescription() {
      return this.description;
   }

   public void setDescription(String description) {
      this.description = description;
   }

   public String getUser() {
      return this.user;
   }

   public void setUser(String user) {
      this.user = user;
   }

   public String getOffset() {
      return this.offset;
   }

   public void setOffset(String offset) {
      this.offset = offset;
   }

   public AclJson getAcl() {
      return this.acl;
   }

   public void setAcl(AclJson acl) {
      this.acl = acl;
   }

   public int getOffsetProtocolVersion() {
      return this.offsetProtocolVersion;
   }

   public void setOffsetProtocolVersion(int offsetProtocolVersion) {
      this.offsetProtocolVersion = offsetProtocolVersion;
   }
}
