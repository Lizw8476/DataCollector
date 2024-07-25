package com.streamsets.pipeline.lib.io.fileref;

import java.io.IOException;
import java.nio.ByteBuffer;

abstract class AbstractPrePostReadOperationPerformingStream extends AbstractWrapperStream {
   AbstractPrePostReadOperationPerformingStream(AutoCloseable stream) {
      super(stream);
   }

   public int read() throws IOException {
      this.performPreReadOperation(1);
      int readByte = super.read();
      this.performPostReadOperation(readByte != -1 ? 1 : 0);
      return readByte;
   }

   public int read(ByteBuffer dst) throws IOException {
      this.performPreReadOperation(dst.remaining());
      int bytesRead = super.read(dst);
      this.performPostReadOperation(bytesRead);
      return bytesRead;
   }

   public int read(byte[] b) throws IOException {
      this.performPreReadOperation(b.length);
      int bytesRead = super.read(b);
      this.performPostReadOperation(bytesRead);
      return bytesRead;
   }

   public int read(byte[] b, int offset, int len) throws IOException {
      this.performPreReadOperation(len - offset);
      int bytesRead = super.read(b, offset, len);
      this.performPostReadOperation(bytesRead);
      return bytesRead;
   }

   protected abstract void performPreReadOperation(int var1);

   protected abstract void performPostReadOperation(int var1);
}
