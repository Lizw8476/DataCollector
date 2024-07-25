package com.streamsets.pipeline.stage.metadata.gen2;

import com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor.HdfsActionsConfig;
import com.streamsets.pipeline.stage.destination.hdfs.metadataexecutor.HdfsMetadataExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataLakeGen2MetadataExecutor extends HdfsMetadataExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(DataLakeGen2MetadataExecutor.class);
   public DataLakeGen2ConnectionConfig dataLakeConnectionConfig;

   public DataLakeGen2MetadataExecutor(DataLakeGen2ConnectionConfig dataLakeConnectionConfig, HdfsActionsConfig actions) {
      super(dataLakeConnectionConfig, actions);
      this.dataLakeConnectionConfig = dataLakeConnectionConfig;
   }
}
