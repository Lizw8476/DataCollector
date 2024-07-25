package com.streamsets.pipeline.stage.processor.couchbase;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.couchbase.CouchbaseConfigBean;
import com.streamsets.pipeline.lib.couchbase.CouchbaseLocationConfig;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import java.util.List;

public class CouchbaseProcessorConfigBean extends CouchbaseConfigBean {
   @ConfigDefBean(
      groups = {"COUCHBASE"}
   )
   public CouchbaseLocationConfig location = new CouchbaseLocationConfig();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "KV",
      label = "Lookup Type",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      description = "Lookup type to perform",
      group = "LOOKUP"
   )
   @ValueChooserModel(LookupChooserValues.class)
   public LookupType lookupType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${record:attribute('doc_id')}",
      label = "Document Key",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      description = "Document key to lookup",
      group = "LOOKUP",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      dependsOn = "lookupType",
      triggeredByValue = {"KV"}
   )
   public String documentKeyEL;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Return Sub-Documents",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      description = "Return specific sub-document properties rather than the full document",
      group = "LOOKUP",
      dependsOn = "lookupType",
      triggeredByValue = {"KV"}
   )
   public boolean useSubdoc;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Sub-Document Mappings",
      description = "Map sub-document properties to field names",
      displayPosition = 31,
      displayMode = DisplayMode.BASIC,
      group = "LOOKUP",
      dependsOn = "useSubdoc",
      triggeredByValue = {"true"}
   )
   @ListBeanModel
   public List subdocMappingConfigs;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Output Field",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      description = "Record field for the lookup data",
      group = "LOOKUP",
      dependsOn = "useSubdoc",
      triggeredByValue = {"false"}
   )
   public String outputField;
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      mode = Mode.SQL,
      defaultValue = "",
      label = "N1QL Query",
      description = "SELECT <property>, ... FROM <bucket> WHERE <property> <operator> <expression>",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      dependsOn = "lookupType",
      triggeredByValue = {"N1QL"},
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "LOOKUP"
   )
   public String n1qlQueryEL;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "N1QL Mappings",
      description = "Map N1QL result properties to field names",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "LOOKUP",
      dependsOn = "lookupType",
      triggeredByValue = {"N1QL"}
   )
   @ListBeanModel
   public List n1qlMappingConfigs;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Submit as Prepared Statement",
      defaultValue = "true",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      description = "Submit the query as a prepared statement",
      group = "LOOKUP",
      dependsOn = "lookupType",
      triggeredByValue = {"N1QL"}
   )
   public boolean n1qlPrepare;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Query Timeout (ms)",
      defaultValue = "75000",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      description = "Milliseconds to wait for the query to complete",
      group = "LOOKUP",
      dependsOn = "lookupType",
      triggeredByValue = {"N1QL"}
   )
   public long n1qlTimeout;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Multiple Value Behavior",
      defaultValue = "FIRST",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      description = "How to handle multiple values",
      group = "LOOKUP",
      dependsOn = "lookupType",
      triggeredByValue = {"N1QL"}
   )
   @ValueChooserModel(MultipleValueChooserValues.class)
   public MultipleValueType multipleValueOperation;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Missing Value Behavior",
      defaultValue = "PASS",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      description = "How to handle missing values",
      group = "LOOKUP"
   )
   @ValueChooserModel(MissingValueChooserValues.class)
   public MissingValueType missingValueOperation;

   public CouchbaseProcessorConfigBean() {
      this.lookupType = LookupType.KV;
      this.multipleValueOperation = MultipleValueType.FIRST;
      this.missingValueOperation = MissingValueType.PASS;
   }
}
