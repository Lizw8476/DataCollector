package com.streamsets.pipeline.stage.executor.remote;

import com.streamsets.pipeline.lib.remote.RemoteConfigBean;
import com.streamsets.pipeline.stage.destination.remote.SFTPRemoteUploadTargetDelegate;
import java.io.IOException;
import org.apache.commons.lang3.StringUtils;

public class SFTPRemoteLocationExecutorDelegate extends SFTPRemoteUploadTargetDelegate implements RemoteLocationExecutorDelegate {
   public SFTPRemoteLocationExecutorDelegate(RemoteConfigBean remoteConfig) {
      super(remoteConfig);
   }

   public void delete(String filePath) throws IOException {
      this.chrootSFTPClient.delete(filePath);
   }

   public boolean move(String sourceFile, String targetDir, boolean overwriteFile) throws IOException {
      String targetFile = StringUtils.appendIfMissing(slashify(targetDir), "/", new CharSequence[0]) + StringUtils.substringAfterLast(sourceFile, "/");
      return this.chrootSFTPClient.rename(sourceFile, targetFile, overwriteFile);
   }
}
