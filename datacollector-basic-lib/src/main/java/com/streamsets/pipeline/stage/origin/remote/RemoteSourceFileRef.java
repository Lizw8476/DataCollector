package com.streamsets.pipeline.stage.origin.remote;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.hashing.HashingUtil;
import com.streamsets.pipeline.lib.io.fileref.AbstractFileRef;
import com.streamsets.pipeline.lib.remote.RemoteFile;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;

final class RemoteSourceFileRef extends AbstractFileRef {
   private final RemoteFile remoteFile;
   private final URI remoteUri;

   private RemoteSourceFileRef(RemoteFile remoteFile, URI remoteUri, int bufferSize, boolean createMetrics, long totalSizeInBytes, double rateLimit) {
      super(ImmutableSet.of(InputStream.class), bufferSize, createMetrics, totalSizeInBytes, rateLimit, false, null, (HashingUtil.HashType)null);
      this.remoteFile = remoteFile;
      this.remoteUri = remoteUri;
   }

   public String toString() {
      return "Remote: URI='" + this.remoteUri + "', File ='" + this.remoteFile.getFilePath() + "'";
   }

   protected AutoCloseable createInputStream(Class streamClassType) throws IOException {
      return this.remoteFile.createInputStream();
   }

   // $FF: synthetic method
   RemoteSourceFileRef(RemoteFile x0, URI x1, int x2, boolean x3, long x4, double x5, Object x6) {
      this(x0, x1, x2, x3, x4, x5);
   }

   static class Builder extends AbstractFileRef.Builder {
      RemoteFile remoteFile;
      URI remoteUri;

      Builder remoteFile(RemoteFile remoteFile) {
         this.remoteFile = remoteFile;
         return this;
      }

      Builder remoteUri(URI remoteUri) {
         this.remoteUri = remoteUri;
         return this;
      }

      public RemoteSourceFileRef build() {
         Utils.checkNotNull(this.remoteFile, "Remote file should not be null");
         Utils.checkNotNull(this.remoteUri, "Remote Uri should not be null");
         return new RemoteSourceFileRef(this.remoteFile, this.remoteUri, this.bufferSize, this.createMetrics, this.totalSizeInBytes, this.rateLimit);
      }
   }
}
