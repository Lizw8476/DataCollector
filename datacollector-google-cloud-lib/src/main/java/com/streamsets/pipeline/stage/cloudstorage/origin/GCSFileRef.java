package com.streamsets.pipeline.stage.cloudstorage.origin;

import com.google.cloud.storage.Blob;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.lib.hashing.HashingUtil;
import com.streamsets.pipeline.lib.io.fileref.AbstractFileRef;
import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;

public final class GCSFileRef extends AbstractFileRef {
   private final Blob blob;

   public GCSFileRef(Blob blob, int bufferSize, boolean createMetrics, long fileSize, double rateLimit, boolean verifyChecksum, String checksum, HashingUtil.HashType checksumAlgorithm) {
      super(ImmutableSet.of(InputStream.class, ReadableByteChannel.class), bufferSize, createMetrics, fileSize, rateLimit, verifyChecksum, checksum, checksumAlgorithm);
      this.blob = blob;
   }

   protected AutoCloseable createInputStream(Class streamClassType) throws IOException {
      ReadableByteChannel readableByteChannel = this.blob.reader(new Blob.BlobSourceOption[0]);
      return (AutoCloseable)(streamClassType.equals(ReadableByteChannel.class) ? readableByteChannel : Channels.newInputStream(readableByteChannel));
   }

   public String toString() {
      return "gs://" + this.blob.getBucket() + "/" + this.blob.getName();
   }

   public static final class Builder extends AbstractFileRef.Builder {
      private Blob blob;

      public Builder blob(Blob blob) {
         this.blob = blob;
         return this;
      }

      public GCSFileRef build() {
         return new GCSFileRef(this.blob, this.bufferSize, this.createMetrics, this.blob.getSize(), this.rateLimit, this.verifyChecksum, this.checksum, this.checksumAlgorithm);
      }
   }
}
