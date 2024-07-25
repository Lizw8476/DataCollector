package com.streamsets.pipeline.lib.io.fileref;

import com.google.common.collect.ImmutableMap;
import com.google.common.hash.Hasher;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import com.streamsets.pipeline.lib.hashing.HashingUtil;
import java.io.IOException;
import java.nio.ByteBuffer;

class ChecksumCalculatingWrapperStream extends AbstractWrapperStream {
   private final Hasher hasher;
   private final HashingUtil.HashType checksumAlgorithm;
   private final StreamCloseEventHandler streamCloseEventHandler;
   private boolean isCalculated;
   private String calculatedChecksum;

   ChecksumCalculatingWrapperStream(AutoCloseable stream, HashingUtil.HashType checksumAlgorithm, StreamCloseEventHandler streamCloseEventHandler) {
      super(stream);
      Utils.checkNotNull(checksumAlgorithm, "checksumAlgorithm");
      this.checksumAlgorithm = checksumAlgorithm;
      this.hasher = HashingUtil.getHasher(checksumAlgorithm).newHasher();
      this.isCalculated = false;
      this.streamCloseEventHandler = streamCloseEventHandler;
   }

   private void updateChecksum(byte[] b, int offset, int len) {
      if (len > 0) {
         this.hasher.putBytes(b, offset, len);
      }

   }

   public int read() throws IOException {
      int readByte = super.read();
      if (readByte != -1) {
         this.hasher.putByte((byte)readByte);
      }

      return readByte;
   }

   public int read(ByteBuffer dst) throws IOException {
      int bytesRead = super.read(dst);
      if (bytesRead > 0) {
         ByteBuffer readOnlyBuffer = dst.asReadOnlyBuffer();
         readOnlyBuffer.flip();
         readOnlyBuffer = readOnlyBuffer.slice();
         byte[] b;
         if (readOnlyBuffer.hasArray()) {
            b = readOnlyBuffer.array();
         } else {
            b = new byte[bytesRead];
            readOnlyBuffer.get(b);
         }

         this.updateChecksum(b, 0, bytesRead);
      }

      return bytesRead;
   }

   public int read(byte[] b) throws IOException {
      int bytesRead = super.read(b);
      this.updateChecksum(b, 0, bytesRead);
      return bytesRead;
   }

   public int read(byte[] b, int offset, int len) throws IOException {
      int bytesRead = super.read(b, offset, len);
      this.updateChecksum(b, offset, bytesRead);
      return bytesRead;
   }

   public void close() throws IOException {
      if (!this.isCalculated) {
         this.calculatedChecksum = this.hasher.hash().toString();
         this.isCalculated = true;
         if (this.streamCloseEventHandler != null) {
            this.streamCloseEventHandler.handleCloseEvent((new ImmutableMap.Builder()).put("checksum", this.getCalculatedChecksum()).put("checksumAlgorithm", this.checksumAlgorithm).build());
         }
      }

      super.close();
   }

   String getCalculatedChecksum() {
      Utils.checkState(this.isCalculated, "Checksum not calculated until close() is called.");
      return this.calculatedChecksum;
   }
}
