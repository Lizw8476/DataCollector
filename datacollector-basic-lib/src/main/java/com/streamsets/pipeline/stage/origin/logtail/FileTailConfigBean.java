package com.streamsets.pipeline.stage.origin.logtail;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.config.PostProcessingOptionsChooserValues;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.List;

public class FileTailConfigBean {
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "The data format in the files (IMPORTANT: if Log, Log4j files with stack traces are not handled)",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Pattern for Multiline",
      defaultValue = "",
      description = "RegEx pattern to detect main lines for Text and Log files with multi-line elements. Use only if required as it impacts reading performance",
      displayPosition = 15,
      displayMode = DisplayMode.ADVANCED,
      group = "DATA_FORMAT",
      dependsOn = "dataFormat",
      triggeredByValue = {"TEXT", "LOG"}
   )
   public String multiLineMainPattern;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Maximum Batch Size",
      description = "Max number of lines that will be sent in a single batch",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "FILES",
      min = 0L,
      max = 2147483647L
   )
   public int batchSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5",
      label = "Batch Wait Time (secs)",
      description = " Maximum amount of time to wait to fill a batch before sending it",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "FILES",
      min = 1L,
      max = 2147483647L
   )
   public int maxWaitTimeSecs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "File to Tail",
      description = "",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "FILES",
      elDefs = {PatternEL.class}
   )
   @ListBeanModel
   public List fileInfos;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Allow Late Directories",
      description = "Enables reading from late-arriving directories. When enabled, the origin does not validate configured paths.",
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED,
      group = "FILES",
      defaultValue = "false"
   )
   public boolean allowLateDirectories = false;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "File Post Processing",
      description = "Action to take after processing a file",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      group = "POST_PROCESSING"
   )
   @ValueChooserModel(PostProcessingOptionsChooserValues.class)
   public PostProcessingOptions postProcessing;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Archive Directory",
      description = "Directory to archive files after they have been processed",
      displayPosition = 200,
      displayMode = DisplayMode.ADVANCED,
      group = "POST_PROCESSING",
      dependsOn = "postProcessing",
      triggeredByValue = {"ARCHIVE"}
   )
   public String archiveDir;
}
