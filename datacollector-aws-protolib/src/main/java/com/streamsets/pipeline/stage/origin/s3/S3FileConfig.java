package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.common.DataFormatConstants;
import java.util.List;

@LimitedPrivate
@Unstable
public class S3FileConfig {
   private static final int MIN_OVERRUN_LIMIT = 65536;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Prefix Pattern",
      description = "An Ant-style path pattern that defines the remaining portion of prefix excluding the common prefix",
      displayPosition = 100,
      group = "#0"
   )
   public String prefixPattern;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "LEXICOGRAPHICAL",
      label = "Read Order",
      description = "Read objects based on the last-modified timestamp or lexicographically ascending key names. When timestamp ordering is used, objects with the same timestamp are ordered based on key names.",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   @ValueChooserModel(ObjectOrderingChooseValues.class)
   public ObjectOrdering objectOrdering;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "File pool size",
      defaultValue = "100",
      description = "When listing and sorting files for processing, this property controls how many files will be sorted and persisted. SDC will perform new file listing only after all the files in the pool have been transferred.",
      displayPosition = 115,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 2147483647L
   )
   public int poolSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Buffer Limit (KB)",
      defaultValue = "128",
      description = "Low level reader buffer limit to avoid out of Memory errors",
      displayPosition = 120,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 2147483647L
   )
   public int overrunLimit;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "File Processing Delay (ms)",
      defaultValue = "10000",
      description = "Milliseconds that must pass after the creation of a file before it can be processed.",
      displayPosition = 125,
      group = "#0",
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      max = 2147483647L
   )
   public int fileProcessingDelay;

   public S3FileConfig() {
      this.objectOrdering = ObjectOrdering.LEXICOGRAPHICAL;
      this.poolSize = 100;
      this.fileProcessingDelay = 10000;
   }

   public void init(Stage.Context context, List issues) {
      this.validate(context, issues);
   }

   private void validate(Stage.Context context, List issues) {
      this.overrunLimit *= 1024;
      if (this.overrunLimit < 65536 || this.overrunLimit >= DataFormatConstants.MAX_OVERRUN_LIMIT) {
         issues.add(context.createConfigIssue(Groups.S3.name(), "s3ConfigBean.s3FileConfig.overrunLimit", Errors.S3_SPOOLDIR_04, new Object[]{64, DataFormatConstants.MAX_OVERRUN_LIMIT / 1024 / 1024}));
      }

      if (this.prefixPattern == null || this.prefixPattern.isEmpty()) {
         issues.add(context.createConfigIssue(Groups.S3.name(), "s3ConfigBean.s3FileConfig.prefixPattern", Errors.S3_SPOOLDIR_06, new Object[0]));
      }

   }
}
