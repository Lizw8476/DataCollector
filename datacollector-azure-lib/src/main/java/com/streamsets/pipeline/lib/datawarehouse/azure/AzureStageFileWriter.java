package com.streamsets.pipeline.lib.datawarehouse.azure;

import com.azure.storage.file.datalake.models.DataLakeStorageException;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.datawarehouse.azure.accessor.AzureAccessor;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureStorageErrors;
import com.streamsets.pipeline.stage.conf.datawarehouse.DataConfigs;
import com.streamsets.pipeline.stage.conf.datawarehouse.StageConfigs;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AzureStageFileWriter extends StageFileWriter {
   private static final Logger LOG = LoggerFactory.getLogger(AzureStageFileWriter.class);
   private final AzureAccessor accessor;

   public AzureStageFileWriter(DataConfigs dataConfigs, StageConfigs stageConfigs, AzureAccessor accessor) {
      super(dataConfigs, stageConfigs);
      this.accessor = accessor;
   }

   protected String upload(String stagePath, byte[] arr, int offset, int len) throws StageException {
      String container = this.getStageConfigs().getAzureContainer();
      LOG.debug("Uploading to container '{}' blob key '{}' of '{}' MBs", new Object[]{container, stagePath, arr.length / 1000 / 1000 + 1});
      byte[] data = Arrays.copyOfRange(arr, 0, len);

      try {
         this.accessor.upload(container, stagePath, data, (long)offset, (long)len);
         return stagePath;
      } catch (DataLakeStorageException var8) {
         throw new StageException(AzureStorageErrors.AZURE_STORAGE_11, new Object[]{stagePath, var8});
      }
   }

   public void remoteCleanUp(String stagedFile) throws StageException {
      String container = this.getStageConfigs().getAzureContainer();

      try {
         this.accessor.delete(container, stagedFile);
      } catch (DataLakeStorageException var4) {
         throw new StageException(AzureStorageErrors.AZURE_STORAGE_12, new Object[]{container, stagedFile, var4});
      }
   }
}
