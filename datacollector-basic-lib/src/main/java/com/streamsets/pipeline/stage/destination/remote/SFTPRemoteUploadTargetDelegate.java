package com.streamsets.pipeline.stage.destination.remote;

import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.remote.RemoteConfigBean;
import com.streamsets.pipeline.lib.remote.RemoteFile;
import com.streamsets.pipeline.lib.remote.SFTPRemoteConnector;
import com.streamsets.pipeline.lib.remote.SFTPRemoteFile;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SFTPRemoteUploadTargetDelegate extends SFTPRemoteConnector implements RemoteUploadTargetDelegate {
   private static final Logger LOG = LoggerFactory.getLogger(SFTPRemoteUploadTargetDelegate.class);

   public SFTPRemoteUploadTargetDelegate(RemoteConfigBean remoteConfig) {
      super(remoteConfig);
   }

   public void initAndConnect(List issues, Target.Context context, URI remoteURI) {
      super.initAndConnect(issues, context, remoteURI, Groups.REMOTE, Groups.CREDENTIALS);
   }

   public RemoteFile getFile(String remotePath) throws IOException {
      return new SFTPRemoteFile(slashify(remotePath), 0L, this.chrootSFTPClient, this.remoteConfig.configuredPrefix);
   }
}
