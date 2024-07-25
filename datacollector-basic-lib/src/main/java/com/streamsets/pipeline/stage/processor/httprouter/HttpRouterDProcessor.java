package com.streamsets.pipeline.stage.processor.httprouter;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import java.util.ArrayList;
import java.util.List;

@StageDef(
   version = 1,
   label = "HTTP Router",
   description = "Passes records to streams based on HTTP Method and URL Path",
   icon = "laneSelector.png",
   outputStreams = StageDef.VariableOutputStreams.class,
   outputStreamsDrivenByConfig = "routerLaneConfigs",
   upgraderDef = "upgrader/HttpRouterDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_ny1_rrk_x2b",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EMR_BATCH}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class HttpRouterDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "",
      displayPosition = 10,
      group = "ROUTER"
   )
   @ListBeanModel
   public List routerLaneConfigs = new ArrayList();

   protected Processor createProcessor() {
      return new HttpRouterProcessor(this.routerLaneConfigs);
   }
}
