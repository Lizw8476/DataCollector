package com.streamsets.pipeline.stage.destination.s3;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.lib.aws.TransferManagerConfig;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class S3TargetConfigBean {
   @ConfigDefBean(
      groups = {"S3", "ADVANCED"}
   )
   public S3ConnectionTargetConfig s3Config;
   @ConfigDefBean(
      groups = {"SSE"}
   )
   public S3TargetSSEConfigBean sseConfig;
   @ConfigDefBean(
      groups = {"ADVANCED"}
   )
   public TransferManagerConfig tmConfig;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      defaultValue = "",
      label = "Partition Prefix",
      description = "Partition to write to. If the partition doesn't exist on Amazon S3, it will be created.",
      displayPosition = 180,
      group = "S3"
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
      group = "S3"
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
      group = "S3"
   )
   public String timeDriverTemplate;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "sdc",
      description = "Prefix for object names that will be uploaded on Amazon S3",
      label = "Object Name Prefix",
      displayPosition = 210,
      displayMode = DisplayMode.ADVANCED,
      group = "S3"
   )
   public String fileNamePrefix;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      description = "Suffix for object names that will be uploaded on Amazon S3. e.g.'txt'",
      label = "Object Name Suffix",
      displayPosition = 220,
      group = "S3"
   )
   public String fileNameSuffix;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      description = "Includes runner IDs in the names of objects written to Amazon S3. Useful in multithreaded pipelines.",
      label = "Include Runner ID",
      displayPosition = 221,
      displayMode = DisplayMode.ADVANCED,
      group = "S3",
      defaultValue = "true"
   )
   public boolean runnerIdInName;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Compress with gzip",
      displayPosition = 230,
      displayMode = DisplayMode.ADVANCED,
      group = "S3"
   )
   public boolean compress;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Add Tags",
      displayPosition = 240,
      displayMode = DisplayMode.ADVANCED,
      group = "S3"
   )
   public boolean addTags;
   @ConfigDef(
      required = true,
      type = Type.MAP,
      label = "Tags",
      description = "Tags to include in newly created objects.",
      displayPosition = 241,
      displayMode = DisplayMode.ADVANCED,
      dependencies = {@Dependency(
   configName = "addTags",
   triggeredByValues = {"true"}
)},
      group = "S3"
   )
   public Map tags = new HashMap();

   public List init(Stage.Context context, List issues, boolean isErrorStage) {
      boolean isWholeFileFormat;
      if (isErrorStage) {
         isWholeFileFormat = false;
      } else {
         isWholeFileFormat = ((DataFormatGeneratorService)context.getService(DataFormatGeneratorService.class)).isWholeFileFormat();
      }

      this.s3Config.init(context, "s3TargetConfigBean.s3Config.", issues, isWholeFileFormat ? 0 : -1);
      if (!isWholeFileFormat && (this.fileNamePrefix == null || this.fileNamePrefix.isEmpty())) {
         issues.add(context.createConfigIssue(Groups.S3.name(), "s3TargetConfigBean.fileNamePrefix", Errors.S3_05, new Object[0]));
      }

      if (this.fileNameSuffix != null && (this.fileNameSuffix.startsWith(".") || this.fileNameSuffix.contains("/"))) {
         issues.add(context.createConfigIssue(Groups.S3.name(), "s3TargetConfigBean.fileNameSuffix", Errors.S3_06, new Object[0]));
      }

      return issues;
   }

   public void destroy() {
      this.s3Config.destroy();
   }
}
