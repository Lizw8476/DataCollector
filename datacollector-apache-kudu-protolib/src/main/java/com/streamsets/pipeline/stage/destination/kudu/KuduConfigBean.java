package com.streamsets.pipeline.stage.destination.kudu;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.operation.ChangeLogFormat;
import com.streamsets.pipeline.lib.operation.ChangeLogFormatChooserValues;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationActionChooserValues;
import com.streamsets.pipeline.stage.common.kudu.KuduConnection;
import java.util.List;

public class KuduConfigBean {
   public static final String CONF_PREFIX = "kuduConfigBean.";
   public static final String CONNECTION_PREFIX = "kuduConfigBean.connection.";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_KUDU",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public KuduConnection connection = new KuduConnection();
   @ConfigDef(
      required = true,
      type = Type.STRING,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      defaultValue = "${record:attribute('tableName')}",
      label = "Table Name",
      description = "Kudu table to write to. If table doesn't exist, records will be treated as error records.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "KUDU"
   )
   public String tableNameTemplate;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Field to Column Mapping",
      description = "Optionally specify additional field mappings when input field name and column name don't match.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "KUDU"
   )
   @ListBeanModel
   public List fieldMappingConfigs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Default Operation",
      description = "Default operation to perform if sdc.operation.type is not set in record header.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "KUDU"
   )
   @ValueChooserModel(KuduOperationChooserValues.class)
   public KuduOperationType defaultOperation;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Change Log Format",
      defaultValue = "NONE",
      description = "If input is a change data capture log, specify the format.",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "KUDU"
   )
   @ValueChooserModel(ChangeLogFormatChooserValues.class)
   public ChangeLogFormat changeLogFormat;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "CLIENT_PROPAGATED",
      label = "External Consistency",
      description = "The external consistency mode",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   @ValueChooserModel(ConsistencyModeChooserValues.class)
   public ConsistencyMode consistencyMode;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Mutation Buffer Space (records)",
      description = "Sets the buffer size that Kudu client uses for a single batch. Should be greater than or equal to the number of records in the batch passed from the pipeline.",
      defaultValue = "1000",
      displayPosition = 15,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public int mutationBufferSpace;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "DISCARD",
      label = "Unsupported Operation Handling",
      description = "Action to take when operation type is not supported",
      displayPosition = 35,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   @ValueChooserModel(UnsupportedOperationActionChooserValues.class)
   public UnsupportedOperationAction unsupportedAction;

   public KuduConfigBean() {
      this.changeLogFormat = ChangeLogFormat.NONE;
   }
}
