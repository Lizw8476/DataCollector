package com.streamsets.pipeline.stage.destination.remote;

import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.remote.FTPRemoteConnector;
import com.streamsets.pipeline.lib.remote.FTPRemoteFile;
import com.streamsets.pipeline.lib.remote.RemoteConfigBean;
import com.streamsets.pipeline.lib.remote.RemoteFile;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import org.apache.commons.vfs2.FileObject;

public class FTPRemoteUploadTargetDelegate extends FTPRemoteConnector implements RemoteUploadTargetDelegate {
   public FTPRemoteUploadTargetDelegate(RemoteConfigBean remoteConfig) {
      super(remoteConfig);
   }

   public void initAndConnect(List issues, Target.Context context, URI remoteURI) {
      super.initAndConnect(issues, context, remoteURI, Groups.REMOTE, Groups.CREDENTIALS);
   }

   public RemoteFile getFile(String remotePath) throws IOException {
      FileObject fileObject = this.resolveChild(remotePath);
      return new FTPRemoteFile(this.relativizeToRoot(fileObject.getName().getPath()), 0L, fileObject, this.remoteConfig.configuredPrefix);
   }
}
