package com.streamsets.stage.config.gcs;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.StageConfigs;
import java.io.File;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GCSStageFileAccessor extends StageFileAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(GCSStageFileAccessor.class);
   private final GCSAccessor accessor;
   private final GCSAccessor.Uploader uploader;

   public GCSStageFileAccessor(DataConfigs dataConfigs, StageConfigs stageConfigs, GCSAccessor gcsAccessor) {
      super(dataConfigs, stageConfigs);
      this.accessor = gcsAccessor;
      this.uploader = gcsAccessor.getUploader();
   }

   protected String upload(String stagePath, byte[] data, int offset, int len) throws StageException {
      String projectId = this.getStageConfig().getGCSProjectId();
      String bucket = this.getStageConfig().getGCSBucket();
      String file = stagePath.contains(this.getStageConfig().getGCSBlobPrefix()) ? stagePath : this.getStageConfig().getGCSBlobPrefix() + stagePath;
      LOG.debug("Uploading to bucket '{}' key file '{}' of '{}' MBs", new Object[]{bucket, file, data.length / 1000 / 1000 + 1});

      try {
         this.uploader.upload(projectId, bucket, file, data, offset, len);
         return stagePath;
      } catch (IOException var9) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_03, new Object[]{stagePath, var9});
      }
   }

   public List list(String prefix) throws StageException {
      return this.accessor.list(this.getStageConfig().getGCSProjectId(), this.getStageConfig().getGCSBucket(), prefix);
   }

   protected File download(String stagePath) throws StageException {
      return this.accessor.downloadBlob(this.getStageConfig().getGCSProjectId(), this.getStageConfig().getGCSBucket(), stagePath);
   }

   public void remoteCleanUp(String stagedFile) {
      this.accessor.deleteBlob(this.getStageConfig().getGCSProjectId(), this.getStageConfig().getGCSBucket(), stagedFile);
   }
}
