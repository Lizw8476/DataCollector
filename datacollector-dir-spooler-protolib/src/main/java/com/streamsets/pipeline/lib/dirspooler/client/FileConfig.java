package com.streamsets.pipeline.lib.dirspooler.client;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.common.DataFormatConstants;
import com.streamsets.pipeline.lib.dirspooler.Errors;
import com.streamsets.pipeline.lib.dirspooler.client.utils.SpoolerUtils;
import java.util.List;

@LimitedPrivate
@Unstable
public class FileConfig {
   private static final int MIN_OVERRUN_LIMIT = 65536;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Common Path",
      description = "Path of requested objects",
      displayPosition = 90,
      group = "#0"
   )
   public String commonPrefix;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "**",
      label = "Path Pattern",
      description = "Ant-style path pattern added after the common path",
      displayPosition = 100,
      group = "#0"
   )
   public String prefixPattern;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Delimiter",
      description = "",
      defaultValue = "/",
      displayPosition = 105,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public String delimiter = "/";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "LEXICOGRAPHICAL",
      label = "Read Order",
      description = "Order to read objects. With timestamp order, objects with the same timestamp are ordered based on names.",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   @ValueChooserModel(ObjectOrderingChooseValues.class)
   public ObjectOrdering objectOrdering;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Object pool size",
      defaultValue = "100",
      description = "Number of objects sorted and listed at one time during processing",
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
      description = "Maximum size of reader buffer to avoid out-of-memory errors",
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

   public FileConfig() {
      this.objectOrdering = ObjectOrdering.LEXICOGRAPHICAL;
      this.poolSize = 100;
      this.fileProcessingDelay = 10000;
   }

   public void init(Stage.Context context, String group, String configPrefix, List issues) {
      this.commonPrefix = SpoolerUtils.normalizePrefix(this.commonPrefix, this.delimiter);
      this.overrunLimit *= 1024;
      if (this.overrunLimit < 65536 || this.overrunLimit >= DataFormatConstants.MAX_OVERRUN_LIMIT) {
         issues.add(context.createConfigIssue(group, configPrefix + "overrunLimit", Errors.SPOOLDIR_105, new Object[]{64, DataFormatConstants.MAX_OVERRUN_LIMIT / 1024 / 1024}));
      }

   }
}
