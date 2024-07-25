package com.streamsets.pipeline.stage.origin.jdbc.cdc.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.MultiValueChooserModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOriginGroup;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOriginSetting;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.DatabaseRoleChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.DatabaseRoleValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.RecordFormatValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.RedoLogOperationChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.StartModeChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.StartModeValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.TruncateHandlingChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.TruncateHandlingValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.WindowModeChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.WindowModeValues;
import java.util.ArrayList;
import java.util.List;

public class OracleCDCOriginOracleConfigurationBean {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Database Role",
      description = "It defines how the database functions in the databases ecosystem.",
      displayPosition = 10,
      group = "ORACLE",
      defaultValue = "PRIMARY"
   )
   @ValueChooserModel(DatabaseRoleChooserValues.class)
   public DatabaseRoleValues databaseRole;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      label = "Tables Filter",
      description = "Tables to monitor. Specify inclusion and exclusion patterns.",
      displayPosition = 20,
      group = "ORACLE",
      defaultValue = "[]]"
   )
   @ListBeanModel
   public List databaseFilter;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "SQL Operations",
      description = "SQL Operations to monitor.",
      displayPosition = 30,
      group = "ORACLE",
      defaultValue = "[\"Insert\", \"Update\", \"Delete\"]"
   )
   @MultiValueChooserModel(RedoLogOperationChooserValues.class)
   public List operationTypes;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Table Truncate Handling",
      description = "Specifies how to treat DDL TRUNCATE statements.",
      displayPosition = 40,
      group = "ORACLE",
      defaultValue = "EVENT"
   )
   @ValueChooserModel(TruncateHandlingChooserValues.class)
   public TruncateHandlingValues truncateHandling;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Case Sensitive Names",
      description = "Enable when monitoring objects with case sensitive names.",
      displayPosition = 50,
      group = "ORACLE",
      defaultValue = "false"
   )
   public boolean caseSensitive;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      label = "Start Mode",
      description = "Determines where to start mining.",
      displayPosition = 60,
      group = "ORACLE",
      defaultValue = "CURRENT"
   )
   @ValueChooserModel(StartModeChooserValues.class)
   public StartModeValues startMode;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Initial System Change Number",
      description = "System change number to use for the first change to extract.",
      displayPosition = 70,
      group = "ORACLE",
      defaultValue = "0",
      min = 0L,
      max = Long.MAX_VALUE,
      dependsOn = "startMode",
      triggeredByValue = {"CHANGE"}
   )
   public long initialChange;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Initial Instant",
      description = "Instant to use for the first change to extract (YYYY-MM-DD HH24:MM:SS).",
      displayPosition = 80,
      group = "ORACLE",
      defaultValue = "",
      dependsOn = "startMode",
      triggeredByValue = {"INSTANT"}
   )
   public String initialInstant;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      label = "Window Mode",
      description = "Determines how to advance mining window.",
      displayPosition = 90,
      group = "ORACLE",
      defaultValue = "CHANGE"
   )
   @ValueChooserModel(WindowModeChooserValues.class)
   public WindowModeValues windowMode;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Window Length (changes)",
      description = "Amount of changes to use as LogMiner sessions window length.",
      displayPosition = 100,
      group = "ORACLE",
      defaultValue = "50000",
      min = 1L,
      max = Long.MAX_VALUE,
      dependsOn = "windowMode",
      triggeredByValue = {"CHANGE"}
   )
   public long windowChangeLength;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Window Length (time)",
      description = "Amount of time to use as LogMiner session window length.",
      displayPosition = 110,
      group = "ORACLE",
      defaultValue = "${5 * MINUTES * 1000}",
      min = 1L,
      max = 2147483647L,
      dependsOn = "windowMode",
      triggeredByValue = {"TIME"},
      elDefs = {TimeEL.class}
   )
   public int windowTimeLength;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Transaction Maximum Duration (ms)",
      description = "Maximum duration from transaction start until the transaction is evicted. Use -1 to set no limit.",
      displayPosition = 120,
      group = "ORACLE",
      defaultValue = "${24 * HOURS * 1000}",
      min = -1L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int maxTransactionDuration;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Transaction Maximum Retention (ms)",
      description = "Maximum time to keep an evicted transaction until completely removed. Use -1 to set no limit.",
      displayPosition = 130,
      group = "ORACLE",
      defaultValue = "${1 * HOURS * 1000}",
      min = -1L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int maxTransactionRetention;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Operations Maximum Gap (ms)",
      description = "Maximum time between transaction consecutive operations until the transaction is evicted. Use -1 to set no limit.",
      displayPosition = 140,
      group = "ORACLE",
      defaultValue = "${15 * MINUTES * 1000}",
      min = -1L,
      max = 2147483647L,
      elDefs = {TimeEL.class}
   )
   public int maxOperationsGap;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Maximum Wait for Archive Logs (ms)",
      description = "Maximum time to wait for available archived logs in an standby database before failing.",
      displayPosition = 150,
      group = "ORACLE",
      defaultValue = "${2 * HOURS * 1000}",
      min = -1L,
      max = 2147483647L,
      dependsOn = "databaseRole",
      triggeredByValue = {"STANDBY"},
      elDefs = {TimeEL.class}
   )
   public int maxArchivedLogsWait;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Track LogMiner Sessions",
      description = "Produce one event each time a LogMiner session is started.",
      displayPosition = 160,
      group = "ORACLE",
      defaultValue = "False",
      elDefs = {TimeEL.class}
   )
   public boolean trackLogMinerSessions;
   public List operationCodes;

   public List init(Stage.Context context, OracleCDCOriginConfigurationBean configuration) {
      this.operationCodes = new ArrayList();
      this.operationTypes.forEach((operation) -> {
         this.operationCodes.add(operation.getCode());
      });
      List issues = new ArrayList();
      if (this.databaseFilter != null) {
         this.databaseFilter.forEach((filter) -> {
            issues.addAll(filter.init(context, configuration));
         });
      }

      issues.addAll(configuration.data.recordFormat == RecordFormatValues.BASIC ? this.validateRecordFormatBasic(context) : this.validateRecordFormatRich(context));
      return issues;
   }

   public List validateRecordFormatBasic(Stage.Context context) {
      List issues = new ArrayList();
      if (this.truncateHandling != TruncateHandlingValues.EVENT) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.TRUNCATE_HANDLING.getLabel(), OracleCDCOriginError.ORACLE_CDC_0070, new Object[0]));
      }

      return issues;
   }

   public List validateRecordFormatRich(Stage.Context context) {
      List issues = new ArrayList();
      return issues;
   }
}
