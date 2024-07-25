package com.streamsets.pipeline.stage.destination.mapreduce;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.config.upgrade.UpgraderUtils;
import java.util.List;

public class MapReduceExecutorUpgrader implements StageUpgrader {
   public List upgrade(List configs, StageUpgrader.Context context) throws StageException {
      int fromVersion = context.getFromVersion();
      int toVersion = context.getToVersion();
      switch (fromVersion) {
         case 1:
            this.upgradeV1ToV2(configs);
            if (toVersion == 2) {
               break;
            }
         case 2:
            this.upgradeV2ToV3(configs);
            break;
         default:
            throw new IllegalStateException(String.format("Unexpected fromVersion %d", fromVersion));
      }

      return configs;
   }

   private void upgradeV1ToV2(List configs) {
      UpgraderUtils.moveAllTo(configs, new String[]{"jobConfig.avroParquetConfig.inputFile", "jobConfig.avroConversionCommonConfig.inputFile", "jobConfig.avroParquetConfig.outputDirectory", "jobConfig.avroConversionCommonConfig.outputDirectory", "jobConfig.avroParquetConfig.keepInputFile", "jobConfig.avroConversionCommonConfig.keepInputFile", "jobConfig.avroParquetConfig.overwriteTmpFile", "jobConfig.avroConversionCommonConfig.overwriteTmpFile"});
   }

   private void upgradeV2ToV3(List configs) {
      configs.add(new Config("jobConfig.avroParquetConfig.timeZoneID", "UTC"));
   }
}
