package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.couchbase.CouchbaseConfigBean;
import com.streamsets.pipeline.lib.couchbase.CouchbaseLocationConfig;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;

public class CouchbaseTargetConfigBean extends CouchbaseConfigBean {
   @ConfigDefBean(
      groups = {"COUCHBASE"}
   )
   public CouchbaseLocationConfig location = new CouchbaseLocationConfig();
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${record:attribute('doc_id')}",
      label = "Document Key",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      description = "Document key to write",
      group = "DOCUMENT",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String documentKeyEL;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "0",
      label = "Document Time-To-Live (seconds)",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      description = "Expiry TTL to apply to each document. 0 or blank means no expiry",
      group = "DOCUMENT",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String documentTtlEL;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UPSERT",
      label = "Default Write Operation",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      description = "Write operation to perform if CDC sdc.operation.type attribute is not set or if sub-document operation type is not specified",
      group = "DOCUMENT"
   )
   @ValueChooserModel(WriteOperationChooserValues.class)
   public WriteOperationType defaultWriteOperation;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "DEFAULT",
      label = "Unsupported Operation Handling",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      description = "Action to take when CDC or sub-document operation type is not supported",
      group = "DOCUMENT"
   )
   @ValueChooserModel(UnsupportedOperationChooserValues.class)
   public UnsupportedOperationType unsupportedOperation;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use CAS",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      description = "Use the couchbase.cas record attribute for writes, if present",
      group = "DOCUMENT"
   )
   public boolean useCas;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Allow Sub-Document Writes",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      description = "Allow sub-document writes if the document already exists. If it does not exist, a regular full document operation will be performed instead.",
      group = "DOCUMENT",
      dependsOn = "dataFormat",
      triggeredByValue = {"JSON"}
   )
   public boolean allowSubdoc;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "${record:attribute('subdoc_path')}",
      label = "Sub-Document Path",
      displayPosition = 61,
      displayMode = DisplayMode.BASIC,
      description = "The path at which to store the sub-document. If no path is provided, the data will be written at the base document path.",
      group = "DOCUMENT",
      elDefs = {RecordEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      dependsOn = "allowSubdoc",
      triggeredByValue = {"true"}
   )
   public String subdocPathEL;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "DEFAULT",
      label = "Sub-Document Operation",
      displayPosition = 62,
      displayMode = DisplayMode.BASIC,
      description = "The sub-document write operation to use. If 'DEFAULT' is selected, the header sdc.operation.type attribute (if it exists) or the Default Write Operation will be used.",
      group = "DOCUMENT",
      dependsOn = "allowSubdoc",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(SubdocOperationChooserValues.class)
   public SubdocOperationType subdocOperation;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "POLL_BASED",
      label = "Durability Method",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      description = "Durability method to be used in write operations. Durable Writes option is only available for Couchbase 6.5 or higher, and requires at least 4 replicas configured on your bucket.",
      group = "DOCUMENT"
   )
   @ValueChooserModel(DurabilityMethodChooserValues.class)
   public DurabilityMethodType durabilityMethod;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Durability Level",
      displayPosition = 75,
      displayMode = DisplayMode.BASIC,
      description = "Durability level to be used by the Durable Writes feature (Couchbase 6.5 or higher) to enforcedurability requirements server-side. Setting a durability level higher than NONE requires at least 4 replicas configured on your bucket.",
      group = "DOCUMENT",
      dependsOn = "durabilityMethod",
      triggeredByValue = {"DURABLE_WRITES"}
   )
   @ValueChooserModel(DurabilityLevelChooserValues.class)
   public DurabilityLevel durabilityLevel;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Replicate To",
      displayPosition = 75,
      displayMode = DisplayMode.BASIC,
      description = "Number of copies of a document to replicate before returning success. This must be less than or equal to the number of replicas configured on your bucket",
      group = "DOCUMENT",
      dependsOn = "durabilityMethod",
      triggeredByValue = {"POLL_BASED"}
   )
   @ValueChooserModel(ReplicateToChooserValues.class)
   public ReplicateTo replicateTo;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Persist To",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      description = "Number of copies of a document to persist before returning success. This must be less than or equal to 1 + the number of replicas configured on your bucket",
      group = "DOCUMENT",
      dependsOn = "durabilityMethod",
      triggeredByValue = {"POLL_BASED"}
   )
   @ValueChooserModel(PersistToChooserValues.class)
   public PersistTo persistTo;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataFormatConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      description = "Data format to use when writing records to Couchbase",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;

   public CouchbaseTargetConfigBean() {
      this.defaultWriteOperation = WriteOperationType.UPSERT;
      this.unsupportedOperation = UnsupportedOperationType.DEFAULT;
      this.subdocOperation = SubdocOperationType.DEFAULT;
      this.durabilityMethod = DurabilityMethodType.POLL_BASED;
      this.durabilityLevel = DurabilityLevel.NONE;
      this.replicateTo = ReplicateTo.NONE;
      this.persistTo = PersistTo.NONE;
      this.dataFormatConfig = new DataGeneratorFormatConfig();
   }
}
