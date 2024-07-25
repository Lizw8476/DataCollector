package com.streamsets.pipeline.stage.processor.kudulookup;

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
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import com.streamsets.pipeline.stage.common.MissingValuesBehaviorChooserValues;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.common.kudu.KuduConnection;
import com.streamsets.pipeline.stage.processor.kv.CacheConfig;
import java.util.List;

public class KuduLookupConfig {
   public static final String CONF_PREFIX = "conf.";
   public static final String CONNECTION_PREFIX = "conf.connection.";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_KUDU",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#1",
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
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      defaultValue = "${record:attribute('tableName')}",
      label = "Kudu Table Name",
      description = "Table name to perform lookup",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "KUDU"
   )
   public String kuduTableTemplate;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Key Columns Mapping",
      description = "Specify the columns used as keys for the lookup. For best performance, include primary key columns.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "KUDU"
   )
   @ListBeanModel
   public List keyColumnMapping;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Column to Output Field Mapping",
      description = "Map column names to SDC field names",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "KUDU"
   )
   @ListBeanModel
   public List outputColumnMapping;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Case Sensitive",
      description = "If not set, the table name and all column names are processed in lowercase",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "KUDU"
   )
   @ListBeanModel
   public boolean caseSensitive;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "SEND_TO_ERROR",
      label = "Missing Lookup Behavior",
      description = "Behavior when lookup did not find a matching record. ",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "KUDU"
   )
   @ValueChooserModel(MissingValuesBehaviorChooserValues.class)
   public MissingValuesBehavior missingLookupBehavior;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Ignore Missing Value in Matching Record",
      description = "Ignore when matching record does not have value in the column specified in Column to Output Field Mapping. Otherwise send to error.",
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED,
      group = "KUDU"
   )
   public boolean ignoreMissing;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Multiple Values Behavior",
      description = "How to handle multiple values ",
      defaultValue = "FIRST_ONLY",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   @ValueChooserModel(KuduLookupMultipleValuesBehaviorChooserValues.class)
   public MultipleValuesBehavior multipleValuesBehavior;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Enable Table Caching",
      description = "Select to enable caching of table information. This improves performance, but should only be used when the table schema does not change often",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "LOOKUP"
   )
   public boolean enableTableCache;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Maximum Table Entries to Cache",
      description = "Maximum number of table entries to cache. If exceeded, oldest values are evicted to make room. Default value is -1 which is unlimited",
      dependsOn = "enableTableCache",
      triggeredByValue = {"true"},
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "LOOKUP"
   )
   public int cacheSize;
   @ConfigDefBean(
      groups = {"LOOKUP"}
   )
   public CacheConfig cache;

   public KuduLookupConfig() {
      this.missingLookupBehavior = MissingValuesBehavior.SEND_TO_ERROR;
      this.ignoreMissing = true;
      this.multipleValuesBehavior = MultipleValuesBehavior.DEFAULT;
      this.cacheSize = -1;
      this.cache = new CacheConfig();
   }
}
