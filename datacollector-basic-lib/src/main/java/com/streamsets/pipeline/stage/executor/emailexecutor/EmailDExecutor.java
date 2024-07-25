package com.streamsets.pipeline.stage.executor.emailexecutor;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DExecutor;
import java.util.List;

@StageDef(
   version = 1,
   label = "Email",
   description = "Sends emails upon receipt of specific events",
   icon = "envelope.png",
   upgraderDef = "upgrader/EmailDExecutor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_pyx_tfp_qz",
   tags = {"Email", "mail"}
)
@ConfigGroups(Groups.class)
@PipelineLifecycleStage
@GenerateResourceBundle
public class EmailDExecutor extends DExecutor {
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Email Configuration",
      description = "Configure Email Messages",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "EMAILS"
   )
   @ListBeanModel
   public List conf;

   protected Executor createExecutor() {
      return new EmailExecutor(this.conf);
   }
}
