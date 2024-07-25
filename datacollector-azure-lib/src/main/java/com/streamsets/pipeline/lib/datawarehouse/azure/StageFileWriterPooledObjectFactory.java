package com.streamsets.pipeline.lib.datawarehouse.azure;

import com.streamsets.pipeline.stage.conf.datawarehouse.AzureDataWarehouseTargetConfig;
import org.apache.commons.pool2.BasePooledObjectFactory;
import org.apache.commons.pool2.PooledObject;
import org.apache.commons.pool2.impl.DefaultPooledObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StageFileWriterPooledObjectFactory extends BasePooledObjectFactory<StageFileWriter> {
   private static final Logger LOG = LoggerFactory.getLogger(StageFileWriterPooledObjectFactory.class);
   private final AzureDataWarehouseTargetConfig config;

   public StageFileWriterPooledObjectFactory(AzureDataWarehouseTargetConfig config) {
      this.config = config;
   }

   public StageFileWriter create() throws Exception {
      LOG.debug("Creating Stage Filer Writer");
      return this.config.createStageFileWriter();
   }

   public PooledObject wrap(StageFileWriter stageFileWriter) {
      return new DefaultPooledObject(stageFileWriter);
   }
}
