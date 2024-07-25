package com.streamsets.pipeline.stage.origin.snowflake.utils;

import com.streamsets.pipeline.stage.origin.snowflake.SnowflakeBulkSourceConfigBean;
import com.streamsets.stage.config.StageFileAccessor;
import org.apache.commons.pool2.BasePooledObjectFactory;
import org.apache.commons.pool2.PooledObject;
import org.apache.commons.pool2.impl.DefaultPooledObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StageFileReaderPooledObjectFactory extends BasePooledObjectFactory<StageFileAccessor> {
   private static final Logger LOG = LoggerFactory.getLogger(StageFileReaderPooledObjectFactory.class);
   private final SnowflakeBulkSourceConfigBean config;

   public StageFileReaderPooledObjectFactory(SnowflakeBulkSourceConfigBean config) {
      this.config = config;
   }

   public StageFileAccessor create() throws Exception {
      LOG.debug("Creating Stage Filer Accessor");
      return this.config.createStageFileAccessor();
   }

   public PooledObject wrap(StageFileAccessor stageFileWriter) {
      return new DefaultPooledObject(stageFileWriter);
   }
}
