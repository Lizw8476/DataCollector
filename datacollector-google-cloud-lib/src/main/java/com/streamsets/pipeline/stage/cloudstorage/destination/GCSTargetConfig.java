package com.streamsets.pipeline.stage.cloudstorage.destination;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.el.TimeUnitEL;
import com.streamsets.pipeline.lib.googlecloud.CloudStorageCredentialsConfig;
import com.streamsets.pipeline.stage.cloudstorage.lib.Errors;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import java.util.List;

public class GCSTargetConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Bucket",
      description = "Expression that will identify bucket for each record.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.IMPLICIT,
      group = "GCS"
   )
   public String bucketTemplate;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Common Prefix",
      description = "",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "GCS"
   )
   public String commonPrefix;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      label = "Partition Prefix",
      description = "Partition to write to. If the partition doesn't exist on GCS, it will be created.",
      displayPosition = 180,
      displayMode = DisplayMode.BASIC,
      group = "GCS"
   )
   public String partitionTemplate;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTC",
      label = "Data Time Zone",
      description = "Time zone to use to resolve the date time of a time-based partition prefix",
      displayPosition = 190,
      displayMode = DisplayMode.ADVANCED,
      group = "GCS"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String timeZoneID;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      defaultValue = "${time:now()}",
      label = "Time Basis",
      description = "Time basis to use for a record. Enter an expression that evaluates to a datetime. To use the processing time, enter ${time:now()}. To use field values, use '${record:value(\"<filepath>\")}'.",
      displayPosition = 200,
      displayMode = DisplayMode.ADVANCED,
      group = "GCS"
   )
   public String timeDriverTemplate;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "sdc",
      description = "Prefix for object names that will be uploaded on GCS",
      label = "Object Name Prefix",
      displayPosition = 210,
      displayMode = DisplayMode.ADVANCED,
      group = "GCS"
   )
   public String fileNamePrefix;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      description = "Suffix for object names that will be uploaded on GCS. e.g.'txt'",
      label = "Object Name Suffix",
      displayPosition = 220,
      displayMode = DisplayMode.ADVANCED,
      group = "GCS",
      dependsOn = "dataFormat",
      triggeredByValue = {"TEXT", "JSON", "DELIMITED", "AVRO", "BINARY", "PROTOBUF", "SDC_JSON", "XML"}
   )
   public String fileNameSuffix;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig;
   @ConfigDefBean(
      groups = {"CREDENTIALS"}
   )
   public CloudStorageCredentialsConfig credentials = new CloudStorageCredentialsConfig();
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Compress with gzip",
      displayPosition = 230,
      displayMode = DisplayMode.ADVANCED,
      group = "GCS",
      dependsOn = "dataFormat",
      triggeredByValue = {"TEXT", "JSON", "DELIMITED", "AVRO", "XML", "PROTOBUF", "SDC_JSON"}
   )
   public boolean compress;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Number Of Retries",
      defaultValue = "10",
      description = "Number of retries done for GCS request failing due to connection errors",
      min = 1L,
      max = 2147483647L,
      group = "GCS",
      displayPosition = 240,
      displayMode = DisplayMode.ADVANCED
   )
   public int numberOfRetries;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Retry Interval (ms)",
      defaultValue = "${unit:toMilliseconds(10, second)}",
      description = "Time to wait before resubmitting a GCS request",
      min = 1L,
      max = 2147483647L,
      group = "GCS",
      displayPosition = 250,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {TimeUnitEL.class}
   )
   public int retryInterval;

   public List init(Stage.Context context, List issues) {
      this.dataGeneratorFormatConfig.init(context, this.dataFormat, "GCS", "gcsTargetConfig.dataFormat", issues);
      if (this.fileNameSuffix != null && (this.fileNameSuffix.startsWith(".") || this.fileNameSuffix.contains("/"))) {
         issues.add(context.createConfigIssue(Groups.GCS.getLabel(), "gcsTargetConfig.fileNameSuffix", Errors.GCS_05, new Object[0]));
      }

      return issues;
   }
}
