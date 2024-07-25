package com.streamsets.datacollector.creation;

import com.streamsets.datacollector.config.PipelineRulesGroups;
import com.streamsets.datacollector.config.RuleDefinitionsWebhookConfig;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.Collections;
import java.util.List;

@GenerateResourceBundle
@StageDef(
   version = 3,
   label = "Pipeline Rules",
   upgrader = RuleDefinitionsConfigUpgrader.class,
   upgraderDef = "upgrader/RuleDefinitionsConfigBeanUpgrader.yaml",
   onlineHelpRefUrl = "not applicable"
)
@ConfigGroups(PipelineRulesGroups.class)
public class RuleDefinitionsConfigBean implements Stage {
   public static final int VERSION = 3;
   @ConfigDef(
      required = false,
      defaultValue = "[]",
      type = Type.LIST,
      label = "Email IDs",
      description = "Email Addresses",
      displayPosition = 76,
      group = "NOTIFICATIONS"
   )
   public List<String> emailIDs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "FULL_ERROR_INFORMATION",
      label = "Error Information Level",
      description = "Level of detail added to email notifications triggered by errors",
      displayPosition = 100,
      group = "NOTIFICATIONS"
   )
   @ValueChooserModel(ErrorInformationLevelValueChooser.class)
   public ErrorInformationLevel errorInformationLevel;
   @ConfigDef(
      required = true,
      defaultValue = "[]",
      type = Type.MODEL,
      label = "Webhooks",
      description = "Webhooks",
      displayPosition = 200,
      group = "NOTIFICATIONS"
   )
   @ListBeanModel
   public List<RuleDefinitionsWebhookConfig> webhookConfigs;

   public List init(Stage.Info info, Stage.Context context) {
      return Collections.emptyList();
   }

   public void destroy() {
   }
}
