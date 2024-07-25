package com.streamsets.stage.config.azure;

import com.azure.core.http.rest.Response;
import com.streamsets.pipeline.api.StageException;
import java.io.File;
import java.util.List;

public interface AzureAccessor {
   Uploader getUploader();

   void delete(String var1, String var2) throws StageException;

   List list(String var1, String var2) throws StageException;

   void download(String var1, String var2, File var3) throws StageException;

   int getContainerPropertiesStatus(String var1);

   public interface Uploader {
      Response upload(String var1, String var2, byte[] var3, int var4, int var5) throws StageException;
   }
}
