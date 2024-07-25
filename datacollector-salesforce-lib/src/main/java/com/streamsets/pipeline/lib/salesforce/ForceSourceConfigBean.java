package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.OffsetEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;

public class ForceSourceConfigBean extends LegacyForceInputConfigBean {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Use Bulk API",
      description = "If enabled, records will be read and written via the Salesforce Bulk API, otherwise, the Salesforce SOAP API will be used.",
      displayPosition = 72,
      displayMode = DisplayMode.BASIC,
      dependsOn = "queryExistingData",
      triggeredByValue = {"true"},
      group = "QUERY"
   )
   public boolean useBulkAPI;
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      mode = Mode.SQL,
      label = "SOQL Query",
      description = "SELECT <offset field>, <more fields>, ... FROM <object name> WHERE <offset field>  >  ${OFFSET} ORDER BY <offset field>",
      elDefs = {OffsetEL.class},
      evaluation = Evaluation.IMPLICIT,
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      dependsOn = "queryExistingData",
      triggeredByValue = {"true"},
      group = "QUERY"
   )
   public String soqlQuery;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NO_REPEAT",
      label = "Repeat Query",
      description = "Select one of the options to repeat the query, or not",
      displayPosition = 85,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "queryExistingData",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "subscribeToStreaming",
   triggeredByValues = {"false"}
)},
      group = "QUERY"
   )
   @ValueChooserModel(ForceRepeatQueryChooserValues.class)
   public ForceRepeatQuery repeatQuery;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "${1 * MINUTES}",
      label = "Query Interval",
      displayPosition = 87,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "queryExistingData",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "subscribeToStreaming",
   triggeredByValues = {"false"}
), @Dependency(
   configName = "repeatQuery",
   triggeredByValues = {"FULL", "INCREMENTAL"}
)},
      elDefs = {TimeEL.class},
      evaluation = Evaluation.IMPLICIT,
      group = "QUERY"
   )
   public long queryInterval;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "000000000000000",
      label = "Initial Offset",
      description = "Initial value to insert for ${offset}. Subsequent queries will use the result of the Next Offset Query",
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "queryExistingData",
   triggeredByValues = {"true"}
)},
      group = "QUERY"
   )
   public String initialOffset;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "Id",
      label = "Offset Field",
      description = "Field checked to track current offset.",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "queryExistingData",
   triggeredByValues = {"true"}
)},
      group = "QUERY"
   )
   public String offsetColumn;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Subscribe for Notifications",
      description = "If enabled, the origin will subscribe to the Force.com Streaming API for notifications.",
      displayPosition = 110,
      displayMode = DisplayMode.BASIC,
      group = "FORCE"
   )
   public boolean subscribeToStreaming;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Subscription Type",
      description = "Select Push Topic (to subscribe to SObject record changes) or Platform Event.",
      defaultValue = "PUSH_TOPIC",
      displayPosition = 120,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "subscribeToStreaming",
   triggeredByValues = {"true"}
)},
      group = "SUBSCRIBE"
   )
   @ValueChooserModel(SubscriptionTypeChooserValues.class)
   public SubscriptionType subscriptionType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Push Topic",
      description = "Push Topic name, for example AccountUpdates. The Push Topic must be defined in your Salesforce environment.",
      displayPosition = 125,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "subscribeToStreaming",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "subscriptionType",
   triggeredByValues = {"PUSH_TOPIC"}
)},
      group = "SUBSCRIBE"
   )
   public String pushTopic;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Platform Event API Name",
      description = "Platform Event API Name, for example Low_Ink__e. The Platform Event must be defined in your Salesforce environment.",
      displayPosition = 125,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "subscribeToStreaming",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "subscriptionType",
   triggeredByValues = {"PLATFORM_EVENT"}
)},
      group = "SUBSCRIBE"
   )
   public String platformEvent;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Change Data Capture Object",
      description = "The object for which you want to receive change events. Leave blank to receive all change events.",
      displayPosition = 126,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "subscribeToStreaming",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "subscriptionType",
   triggeredByValues = {"CDC"}
)},
      group = "SUBSCRIBE"
   )
   public String cdcObject;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Replay Option",
      description = "Choose which events to receive when the pipeline first starts.",
      defaultValue = "NEW_EVENTS",
      displayPosition = 127,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "subscribeToStreaming",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "subscriptionType",
   triggeredByValues = {"PLATFORM_EVENT", "CDC"}
)},
      group = "SUBSCRIBE"
   )
   @ValueChooserModel(ReplayOptionChooserValues.class)
   public ReplayOption replayOption;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Streaming Buffer Size",
      description = "Streaming buffer size, in bytes. Increase this if you see 'buffering capacity exceeded' errors.",
      defaultValue = "1048576",
      displayPosition = 128,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "subscribeToStreaming",
   triggeredByValues = {"true"}
)},
      group = "SUBSCRIBE"
   )
   public long streamingBufferSize;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Disable Query Validation",
      description = "Disables validation of query formatting such as presence of ${OFFSET} or ORDER BY clause.",
      defaultValue = "false",
      displayPosition = 300,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public boolean disableValidation;
   @ConfigDefBean(
      groups = {"FORCE", "QUERY", "SUBSCRIBE", "ADVANCED"}
   )
   public BasicConfig basicConfig;

   public ForceSourceConfigBean() {
      this.subscriptionType = SubscriptionType.PUSH_TOPIC;
      this.replayOption = ReplayOption.NEW_EVENTS;
      this.disableValidation = false;
      this.basicConfig = new BasicConfig();
   }
}
