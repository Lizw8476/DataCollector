package com.streamsets.stage.config.azure;

import com.azure.core.http.rest.Response;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.StageConfigs;
import java.io.File;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AzureStageFileAccessor extends StageFileAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(AzureStageFileAccessor.class);
   private final AzureAccessor accessor;
   private final AzureAccessor.Uploader uploader;

   public AzureStageFileAccessor(DataConfigs dataConfigs, StageConfigs stageConfigs, AzureAccessor accessor) {
      super(dataConfigs, stageConfigs);
      this.accessor = accessor;
      this.uploader = accessor.getUploader();
   }

   protected String upload(String stagePath, byte[] data, int offset, int len) throws StageException {
      String container = this.getStageConfig().getAzureContainer();
      String file = stagePath.contains(this.getStageConfig().getAzurePrefix()) ? stagePath : this.getStageConfig().getAzurePrefix() + stagePath;
      LOG.debug("Uploading to container '{}' key '{}' of '{}' MBs", new Object[]{container, file, data.length / 1000 / 1000 + 1});
      Response response = this.uploader.upload(container, file, data, offset, len);
      int status = response.getStatusCode();
      if (status != 200 && status != 201) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_03, new Object[]{status, ""});
      } else {
         return stagePath;
      }
   }

   public void remoteCleanUp(String stagePath) throws StageException {
      String container = this.getStageConfig().getAzureContainer();
      String file = stagePath.contains(this.getStageConfig().getAzurePrefix()) ? stagePath : this.getStageConfig().getAzurePrefix() + stagePath;
      this.accessor.delete(container, file);
   }

   public List list(String stagePath) throws StageException {
      String container = this.getStageConfig().getAzureContainer();
      String file = stagePath.contains(this.getStageConfig().getAzurePrefix()) ? stagePath : this.getStageConfig().getAzurePrefix() + stagePath;
      return this.accessor.list(container, file);
   }

   protected File download(String stagePath) throws StageException {
      String container = this.getStageConfig().getAzureContainer();
      String file = stagePath.contains(this.getStageConfig().getAzurePrefix()) ? stagePath : this.getStageConfig().getAzurePrefix() + stagePath;
      File tmpFile = this.createTempFile("AzureStageFile").toFile();

      try {
         this.accessor.download(container, file, tmpFile);
         return tmpFile;
      } catch (StageException var6) {
         tmpFile.delete();
         throw var6;
      }
   }
}
