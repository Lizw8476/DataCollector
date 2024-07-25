package com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroconvert;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;

public class AvroConversionCommonConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Input Avro File",
      description = "Absolute path to the input avro file on HDFS.",
      defaultValue = "${record:value('/filepath')}",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "AVRO_CONVERSION",
      dependsOn = "jobType^",
      triggeredByValue = {"AVRO_PARQUET", "AVRO_ORC"},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String inputFile;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Output Directory",
      description = "Absolute path to the destination directory on HDFS.",
      defaultValue = "",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "AVRO_CONVERSION",
      dependsOn = "jobType^",
      triggeredByValue = {"AVRO_PARQUET", "AVRO_ORC"},
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String outputDirectory;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Keep Avro Input File",
      description = "If checked, the input file will not be removed after the MapReduce converter job ends.",
      defaultValue = "false",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "AVRO_CONVERSION",
      dependsOn = "jobType^",
      triggeredByValue = {"AVRO_PARQUET", "AVRO_ORC"}
   )
   public boolean keepInputFile;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Overwrite Temporary File",
      description = "If the temporary file exists, overwrite it.",
      defaultValue = "false",
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "AVRO_CONVERSION",
      dependsOn = "jobType^",
      triggeredByValue = {"AVRO_PARQUET", "AVRO_ORC"}
   )
   public boolean overwriteTmpFile = false;
}
