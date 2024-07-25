package com.streamsets.pipeline.stage.executor.remote;

import com.streamsets.pipeline.lib.remote.RemoteConfigBean;
import com.streamsets.pipeline.stage.destination.remote.FTPRemoteUploadTargetDelegate;
import java.io.IOException;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.vfs2.FileObject;
import org.apache.commons.vfs2.NameScope;

public class FTPRemoteLocationExecutorDelegate extends FTPRemoteUploadTargetDelegate implements RemoteLocationExecutorDelegate {
   public FTPRemoteLocationExecutorDelegate(RemoteConfigBean remoteConfig) {
      super(remoteConfig);
   }

   public void delete(String filePath) throws IOException {
      FileObject fileObject = this.resolveChild(filePath);
      fileObject.delete();
   }

   public boolean move(String sourceFile, String targetDir, boolean overwriteFile) throws IOException {
      FileObject targetFolder = this.resolveChild(targetDir);
      targetFolder.createFolder();
      String targetFileName = StringUtils.appendIfMissing(targetFolder.getName().getPath(), "/", new CharSequence[0]) + StringUtils.substringAfterLast(sourceFile, "/");
      FileObject targetFile = targetFolder.resolveFile(targetFileName, NameScope.DESCENDENT);
      if (!overwriteFile && targetFile.exists()) {
         return false;
      } else {
         this.resolveChild(sourceFile).moveTo(targetFile);
         targetFile.close();
         return true;
      }
   }
}
