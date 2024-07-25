package com.streamsets.stage.config.utils;

import com.streamsets.stage.config.StageFileAccessor;
import org.apache.commons.pool2.BasePooledObjectFactory;
import org.apache.commons.pool2.PooledObject;
import org.apache.commons.pool2.impl.DefaultPooledObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StageFileAccessorPooledObjectFactory extends BasePooledObjectFactory<StageFileAccessor> {
   private static final Logger LOG = LoggerFactory.getLogger(StageFileAccessorPooledObjectFactory.class);
   private final StageFileAccessorCreator creator;

   public StageFileAccessorPooledObjectFactory(StageFileAccessorCreator creator) {
      this.creator = creator;
   }

   public StageFileAccessor create() throws Exception {
      LOG.debug("Creating Stage File Accessor");
      return this.creator.create();
   }

   public PooledObject wrap(StageFileAccessor stageFileAccessor) {
      return new DefaultPooledObject(stageFileAccessor);
   }

   public interface StageFileAccessorCreator {
      StageFileAccessor create();
   }
}
