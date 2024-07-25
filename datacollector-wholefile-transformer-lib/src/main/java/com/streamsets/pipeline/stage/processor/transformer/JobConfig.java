package com.streamsets.pipeline.stage.processor.transformer;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.el.SdcEL;
import com.streamsets.pipeline.lib.converter.AvroParquetConfig;
import com.streamsets.pipeline.lib.el.DataUnitsEL;
import com.streamsets.pipeline.lib.el.RecordEL;

public class JobConfig {
   public static final String TEMPDIR = "jobConfig.tempDir";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Job Type",
      description = "Type of job that will be executed.",
      defaultValue = "AVRO_PARQUET",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "JOB"
   )
   @ValueChooserModel(JobTypeChooserValues.class)
   public JobType jobType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "/tmp/out/.parquet",
      label = "Temporary File Directory",
      description = "Directory for the temporary Parquet files",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "JOB",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String tempDir = "";
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = ".avro_to_parquet_tmp_conversion_",
      label = "Files Prefix",
      description = "File name prefix",
      displayPosition = 21,
      displayMode = DisplayMode.ADVANCED,
      group = "JOB",
      elDefs = {SdcEL.class}
   )
   public String uniquePrefix;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = ".parquet",
      label = "Files Suffix",
      description = "File name suffix e.g.'.parquet'",
      displayPosition = 22,
      displayMode = DisplayMode.ADVANCED,
      group = "JOB"
   )
   public String fileNameSuffix;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "8192",
      label = "Buffer Size (bytes)",
      description = "Size of the Buffer used to copy the file.",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "JOB",
      min = 1L,
      max = 2147483647L
   )
   public int wholeFileMaxObjectLen = 8192;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "-1",
      label = "Rate per second",
      description = "Rate / sec to manipulate bandwidth requirements for File Transfer. Use <= 0 to opt out. Default unit is B/sec",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "JOB",
      elDefs = {DataUnitsEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String rateLimit = "-1";
   @ConfigDefBean
   public AvroParquetConfig avroParquetConfig;
}
