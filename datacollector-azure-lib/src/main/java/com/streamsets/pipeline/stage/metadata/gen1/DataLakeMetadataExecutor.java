package com.streamsets.pipeline.stage.metadata.gen1;

import com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor.HdfsActionsConfig;
import com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor.HdfsMetadataExecutor;

public class DataLakeMetadataExecutor extends HdfsMetadataExecutor {
   public DataLakeConnectionConfig dataLakeConnectionConfig;

   public DataLakeMetadataExecutor(DataLakeConnectionConfig dataLakeConnectionConfig, HdfsActionsConfig actions) {
      super(dataLakeConnectionConfig, actions);
      this.dataLakeConnectionConfig = dataLakeConnectionConfig;
   }
}
