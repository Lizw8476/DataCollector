package com.streamsets.pipeline.stage.devtest.rawdata;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;

@GenerateResourceBundle
@StageDef(
   version = 3,
   label = "Dev Raw Data Source",
   description = "Add Raw data to the source.",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.EDGE},
   icon = "dev.png",
   upgrader = RawDataSourceUpgrader.class,
   upgraderDef = "upgrader/RawDataDSource.yaml",
   producesEvents = true,
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=concept_czx_ktn_ht",
   services = {@ServiceDependency(
   service = DataFormatParserService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "DELIMITED,JSON,LOG,SDC_JSON,TEXT,XML"
), @ServiceConfiguration(
   name = "dataFormat",
   value = "JSON"
)}
)}
)
@ConfigGroups(RawDataSourceGroups.class)
public class RawDataDSource extends DSource {
   private static final String DEFAULT_RAW_DATA = "{\n  \"f1\": \"abc\",\n  \"f2\": \"xyz\",\n  \"f3\": \"lmn\"\n}";
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      mode = Mode.JSON,
      label = "Raw Data",
      defaultValue = "{\n  \"f1\": \"abc\",\n  \"f2\": \"xyz\",\n  \"f3\": \"lmn\"\n}",
      evaluation = Evaluation.IMPLICIT,
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "RAW"
   )
   public String rawData;
   @ConfigDef(
      required = true,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Stop After First Batch",
      displayPosition = 2,
      displayMode = DisplayMode.BASIC,
      group = "RAW"
   )
   public boolean stopAfterFirstBatch = false;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      mode = Mode.JSON,
      label = "Event Data",
      defaultValue = "",
      evaluation = Evaluation.IMPLICIT,
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "EVENT"
   )
   public String eventData;

   protected Source createSource() {
      return new RawDataSource(this.rawData, this.eventData, this.stopAfterFirstBatch);
   }
}
