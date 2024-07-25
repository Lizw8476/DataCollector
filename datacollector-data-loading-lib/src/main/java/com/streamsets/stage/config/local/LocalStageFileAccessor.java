package com.streamsets.stage.config.local;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.StageConfigs;
import java.io.File;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LocalStageFileAccessor extends StageFileAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(LocalStageFileAccessor.class);
   private final LocalFileAccessor accessor;

   public LocalStageFileAccessor(DataConfigs dataConfigs, StageConfigs stageConfigs, LocalFileAccessor accessor) {
      super(dataConfigs, stageConfigs);
      this.accessor = accessor;
   }

   protected String upload(String stagePath, byte[] data, int offset, int len) throws StageException {
      String directory = this.getStageConfig().getLocalDirectory();
      String name = stagePath.contains(this.getStageConfig().getLocalPrefix()) ? stagePath : this.getStageConfig().getLocalPrefix() + stagePath;
      LOG.debug("Copying to '{}' key file '{}' of '{}' MBs", new Object[]{directory, name, data.length / 1000 / 1000 + 1});
      return this.accessor.createFile(directory, name, data, offset, len).getAbsolutePath();
   }

   protected File download(String stagePath) throws StageException {
      return new File(stagePath);
   }

   public List list(String prefix) throws StageException {
      return this.accessor.list(prefix);
   }

   public void remoteCleanUp(String stagedFile) {
      this.accessor.deleteFile(stagedFile);
   }
}
