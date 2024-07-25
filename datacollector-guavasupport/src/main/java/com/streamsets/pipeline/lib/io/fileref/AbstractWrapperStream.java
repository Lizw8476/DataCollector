package com.streamsets.pipeline.lib.io.fileref;

import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.ReadableByteChannel;

public abstract class AbstractWrapperStream extends InputStream implements ReadableByteChannel {
   private final AutoCloseable stream;

   AbstractWrapperStream(AutoCloseable stream) {
      this.stream = stream;
   }

   private void checkState(Class baseClass) {
      Utils.checkState(baseClass.isAssignableFrom(this.stream.getClass()), Utils.format("Unsupported read method for : {}", new Object[]{this.stream.getClass().getName()}));
   }

   public int read() throws IOException {
      this.checkState(InputStream.class);
      return ((InputStream)this.stream).read();
   }

   public int read(byte[] b) throws IOException {
      this.checkState(InputStream.class);
      return ((InputStream)this.stream).read(b);
   }

   public int read(byte[] b, int offset, int len) throws IOException {
      this.checkState(InputStream.class);
      return ((InputStream)this.stream).read(b, offset, len);
   }

   public int available() throws IOException {
      this.checkState(InputStream.class);
      return ((InputStream)this.stream).available();
   }

   public boolean markSupported() {
      this.checkState(InputStream.class);
      return ((InputStream)this.stream).markSupported();
   }

   public void mark(int readLimit) {
      this.checkState(InputStream.class);
      ((InputStream)this.stream).mark(readLimit);
   }

   public void reset() throws IOException {
      this.checkState(InputStream.class);
      ((InputStream)this.stream).reset();
   }

   public long skip(long n) throws IOException {
      this.checkState(InputStream.class);
      return ((InputStream)this.stream).skip(n);
   }

   public int read(ByteBuffer dst) throws IOException {
      this.checkState(ReadableByteChannel.class);
      return ((ReadableByteChannel)this.stream).read(dst);
   }

   public boolean isOpen() {
      this.checkState(ReadableByteChannel.class);
      return ((ReadableByteChannel)this.stream).isOpen();
   }

   public void close() throws IOException {
      try {
         this.stream.close();
      } catch (Exception var2) {
         throw new IOException(var2);
      }
   }
}
