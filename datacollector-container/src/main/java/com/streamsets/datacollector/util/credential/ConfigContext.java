package com.streamsets.datacollector.util.credential;

class ConfigContext {
   private String pipelineId;
   private String stageId;
   private String configName;

   String getPipelineId() {
      return this.pipelineId;
   }

   void setPipelineId(String pipelineId) {
      this.pipelineId = pipelineId;
   }

   String getStageId() {
      return this.stageId;
   }

   void setStageId(String stageId) {
      this.stageId = stageId;
   }

   String getConfigName() {
      return this.configName;
   }

   void setConfigName(String configName) {
      this.configName = configName;
   }

   ConfigContext cloneContext() {
      ConfigContext context = new ConfigContext();
      context.setPipelineId(this.pipelineId);
      context.setStageId(this.stageId);
      context.setConfigName(this.configName);
      return context;
   }
}
