package com.streamsets.pipeline.stage.config.elasticsearch;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.CharsetChooserValues;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.el.DataUtilEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.destination.elasticsearch.ElasticsearchOperationChooserValues;
import com.streamsets.pipeline.stage.destination.elasticsearch.ElasticsearchOperationType;
import com.streamsets.pipeline.stage.destination.elasticsearch.UnsupportedOperationAction;
import com.streamsets.pipeline.stage.destination.elasticsearch.UnsupportedOperationActionChooserValues;

public class ElasticsearchTargetConfig extends ElasticsearchConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${time:now()}",
      label = "Time Basis",
      description = "Time basis to use for a record. Enter an expression that evaluates to a datetime. To use the processing time, enter ${time:now()}. To use field values, use '${record:value(\"<field path>\")}'.",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "ELASTIC_SEARCH",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String timeDriver;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTC",
      label = "Data Time Zone",
      description = "Time zone to use to resolve the datetime of a time based index",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "ELASTIC_SEARCH"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String timeZoneID;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Index",
      description = "",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "ELASTIC_SEARCH",
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String indexTemplate;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Mapping",
      description = "",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "ELASTIC_SEARCH",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String typeTemplate = "";
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Document ID",
      description = "An expression which evaluates to a document ID. Required for create/update/delete. Optional for index, leave blank to use auto-generated IDs.",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "ELASTIC_SEARCH",
      elDefs = {RecordEL.class, DataUtilEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String docIdTemplate;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Parent ID",
      description = "An expression which evaluates to a document ID for the parent in a parent/child hierarchy.",
      displayPosition = 85,
      displayMode = DisplayMode.ADVANCED,
      group = "ELASTIC_SEARCH",
      elDefs = {RecordEL.class, DataUtilEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String parentIdTemplate;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Routing",
      description = "An expression which evaluates to a document ID whose shard will be indexed on.",
      displayPosition = 87,
      displayMode = DisplayMode.ADVANCED,
      group = "ELASTIC_SEARCH",
      elDefs = {RecordEL.class, DataUtilEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String routingTemplate;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTF-8",
      label = "Data Charset",
      displayPosition = 90,
      displayMode = DisplayMode.ADVANCED,
      group = "ELASTIC_SEARCH"
   )
   @ValueChooserModel(CharsetChooserValues.class)
   public String charset;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "INDEX",
      label = "Default Operation",
      description = "Default operation to perform if sdc.operation.type is not set in record header.",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "ELASTIC_SEARCH"
   )
   @ValueChooserModel(ElasticsearchOperationChooserValues.class)
   public ElasticsearchOperationType defaultOperation;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "DISCARD",
      label = "Unsupported Operation Handling",
      description = "Action to take when operation type is not supported",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      group = "ELASTIC_SEARCH"
   )
   @ValueChooserModel(UnsupportedOperationActionChooserValues.class)
   public UnsupportedOperationAction unsupportedAction;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      mode = Mode.JSON,
      elDefs = {RecordEL.class},
      label = "Additional Properties",
      description = "Additional properties for the request",
      defaultValue = "{\n}",
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 120,
      displayMode = DisplayMode.ADVANCED,
      group = "ELASTIC_SEARCH"
   )
   public String rawAdditionalProperties;

   public ElasticsearchTargetConfig() {
      this.defaultOperation = ElasticsearchOperationType.INDEX;
      this.unsupportedAction = UnsupportedOperationAction.DISCARD;
   }
}
