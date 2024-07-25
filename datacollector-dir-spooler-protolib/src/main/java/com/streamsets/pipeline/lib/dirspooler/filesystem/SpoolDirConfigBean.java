package com.streamsets.pipeline.lib.dirspooler.filesystem;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.PostProcessingOptions;
import com.streamsets.pipeline.config.PostProcessingOptionsChooserValues;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;

public class SpoolDirConfigBean {
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "Format of data in the files",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Files Directory",
      description = "Use a local directory",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "FILES"
   )
   public String spoolDir;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1",
      label = "Number of Threads",
      description = "Number of parallel threads that read data",
      displayPosition = 11,
      group = "FILES",
      displayMode = DisplayMode.ADVANCED,
      min = 1L
   )
   public int numberOfThreads = 1;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "File Name Pattern Mode",
      description = "Select whether the File Name Pattern specified uses glob pattern syntax or regex syntax.",
      defaultValue = "GLOB",
      displayPosition = 15,
      displayMode = DisplayMode.ADVANCED,
      group = "FILES"
   )
   @ValueChooserModel(PathMatcherModeChooserValues.class)
   public PathMatcherMode pathMatcherMode;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "File Name Pattern",
      description = "A glob or regular expression that defines the pattern of the file names in the directory.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "FILES"
   )
   public String filePattern;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "LEXICOGRAPHICAL",
      label = "Read Order",
      description = "Read files based on the last-modified timestamp or lexicographically ascending file names. When timestamp ordering is used, files with the same timestamp are ordered based on file names.",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "FILES"
   )
   @ValueChooserModel(FileOrderingChooseValues.class)
   public FileOrdering useLastModified;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Process Subdirectories",
      description = "Process files in subdirectories of Files Directory.  Only file names matching File Name Pattern will be processed.",
      displayPosition = 31,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "useLastModified",
      triggeredByValue = {"TIMESTAMP"},
      group = "FILES"
   )
   public boolean processSubdirectories;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5000",
      label = "File Processing Delay (ms)",
      description = "Milliseconds that must pass after the last modification of a file before it can be processed",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "FILES",
      min = 0L,
      max = 2147483647L
   )
   public int fileProcessingDelay;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Allow Late Directory",
      description = "Enables reading from a late-arriving directory. When enabled, the origin does not validate the configured path.",
      displayPosition = 50,
      group = "FILES",
      displayMode = DisplayMode.ADVANCED,
      defaultValue = "false"
   )
   public boolean allowLateDirectory;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Buffer Limit (KB)",
      defaultValue = "128",
      description = "Low level reader buffer limit to avoid out of Memory errors",
      displayPosition = 70,
      group = "FILES",
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 2147483647L
   )
   public int overrunLimit;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Batch Size (recs)",
      defaultValue = "1000",
      description = "Max number of records per batch",
      displayPosition = 43,
      group = "FILES",
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 2147483647L
   )
   public int batchSize;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "60",
      label = "Batch Wait Time (secs)",
      description = "Max time to wait for new files before sending an empty batch",
      displayPosition = 48,
      group = "FILES",
      displayMode = DisplayMode.ADVANCED,
      min = 1L
   )
   public long poolingTimeoutSecs;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Files Soft Limit",
      description = "Maximum number of files added to the processing queue at one time. This is a soft limit and can be temporarily exceeded.",
      displayPosition = 60,
      group = "FILES",
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 2147483647L
   )
   public int maxSpoolFiles;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "100000",
      label = "Max Files Hard Limit",
      description = "Maximum number of files added to the processing queue at initialization. This is a hard limit and will not be exceeded. Set it to -1 to disable the limit. High volumes of files may make the pipeline to take a long time to start.",
      displayPosition = 61,
      group = "FILES",
      displayMode = DisplayMode.ADVANCED,
      min = -1L
   )
   public int maxTotalSpoolFiles;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5",
      label = "Spooling Period (secs)",
      description = "Max time period to spool the files",
      displayPosition = 65,
      group = "FILES",
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 2147483647L
   )
   public long spoolingPeriod;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "First File to Process",
      description = "When configured, the Data Collector does not process earlier (naturally ascending order) file names",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "FILES"
   )
   public String initialFileToProcess;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Error Directory",
      description = "Directory for files that could not be fully processed",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "POST_PROCESSING"
   )
   public String errorArchiveDir;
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
      group = "POST_PROCESSING",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "postProcessing",
      triggeredByValue = {"ARCHIVE"}
   )
   public String archiveDir;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Archive Retention Time (mins)",
      description = "How long archived files should be kept before deleting, a value of zero means forever",
      displayPosition = 210,
      group = "POST_PROCESSING",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "postProcessing",
      triggeredByValue = {"ARCHIVE"},
      min = 0L
   )
   public long retentionTimeMins;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Ignore Temporary Files",
      description = "Ignore temporary files created by a Local FS Destination",
      displayPosition = 220,
      group = "FILES",
      displayMode = DisplayMode.ADVANCED
   )
   public boolean ignoreTmpFiles;

   public SpoolDirConfigBean() {
      this.useLastModified = FileOrdering.LEXICOGRAPHICAL;
      this.allowLateDirectory = false;
      this.maxTotalSpoolFiles = 100000;
      this.spoolingPeriod = 5L;
   }
}
