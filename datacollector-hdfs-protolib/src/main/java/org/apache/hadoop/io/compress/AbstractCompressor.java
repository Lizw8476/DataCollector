package org.apache.hadoop.io.compress;

import java.io.IOException;
import org.apache.hadoop.conf.Configuration;
import org.slf4j.Logger;

public abstract class AbstractCompressor implements Compressor {
   public static final String SDC = "SDC";
   private byte[] uncompressedBuf;
   private int uncompressedBufLen;
   private byte[] userBuf;
   private int userBufOff;
   private int userBufLen;
   private byte[] compressedBuf;
   private int compressedBufOff;
   private int compressedBufLen;
   private boolean finish;
   private boolean finished;
   private long bytesRead;
   private long bytesWritten;

   protected AbstractCompressor(int bufferSize) {
      this.uncompressedBuf = new byte[bufferSize];
      this.compressedBuf = new byte[bufferSize];
      this.getLogger().debug("SDC <init> buffer={}", bufferSize);
   }

   protected abstract Logger getLogger();

   public void setInput(byte[] b, int off, int len) {
      this.getLogger().debug("SDC setInput() len={}", len);
      if (b == null) {
         throw new NullPointerException();
      } else if (off >= 0 && len >= 0 && off <= b.length - len) {
         this.finished = false;
         if (len > this.uncompressedBuf.length - this.uncompressedBufLen) {
            this.userBuf = b;
            this.userBufOff = off;
            this.userBufLen = len;
         } else {
            System.arraycopy(b, off, this.uncompressedBuf, this.uncompressedBufLen, len);
            this.uncompressedBufLen += len;
         }

         this.bytesRead += (long)len;
      } else {
         throw new ArrayIndexOutOfBoundsException();
      }
   }

   public boolean needsInput() {
      return this.compressedBufLen <= 0 && this.uncompressedBuf.length - this.uncompressedBufLen != 0 && this.userBufLen <= 0;
   }

   public void setDictionary(byte[] b, int off, int len) {
   }

   public long getBytesRead() {
      return this.bytesRead;
   }

   public long getBytesWritten() {
      return this.bytesWritten;
   }

   public void finish() {
      this.getLogger().debug("SDC finish()");
      this.finish = true;
   }

   public boolean finished() {
      boolean b = this.finish && this.finished && this.compressedBufLen == 0;
      this.getLogger().debug("SDC finished(): {}", b);
      return b;
   }

   protected abstract int compressBuffer(byte[] var1, int var2, byte[] var3);

   public int compress(byte[] b, int off, int len) throws IOException {
      if (b == null) {
         throw new NullPointerException();
      } else if (off >= 0 && len >= 0 && off <= b.length - len) {
         int n = this.compressedBufLen;
         if (n > 0) {
            n = Math.min(n, len);
            System.arraycopy(this.compressedBuf, this.compressedBufOff, b, off, n);
            this.compressedBufOff += n;
            this.compressedBufLen -= n;
            this.bytesWritten += (long)n;
            this.getLogger().debug("SDC compress() len={}", n);
            return n;
         } else {
            this.compressedBufOff = 0;
            this.compressedBufLen = 0;
            if (this.uncompressedBufLen == 0) {
               if (this.userBufLen > 0) {
                  n = Math.min(this.userBufLen, this.uncompressedBuf.length);
                  System.arraycopy(this.userBuf, this.userBufOff, this.uncompressedBuf, this.uncompressedBufLen, n);
                  this.uncompressedBufLen += n;
                  this.userBufOff += n;
                  this.userBufLen -= n;
               }

               if (this.uncompressedBufLen == 0) {
                  this.finished = true;
                  this.getLogger().debug("SDC compress() len=0");
                  return 0;
               }
            }

            n = this.compressBuffer(this.uncompressedBuf, this.uncompressedBufLen, this.compressedBuf);
            this.compressedBufLen += n;
            this.uncompressedBufLen = 0;
            if (this.userBufLen == 0) {
               this.finished = true;
            }

            n = Math.min(this.compressedBufLen, len);
            System.arraycopy(this.compressedBuf, 0, b, off, n);
            this.compressedBufOff = n;
            this.compressedBufLen -= n;
            this.bytesWritten += (long)n;
            this.getLogger().debug("SDC compress() len={}", n);
            return n;
         }
      } else {
         throw new ArrayIndexOutOfBoundsException();
      }
   }

   private void clear() {
      this.finish = false;
      this.finished = false;
      this.uncompressedBufLen = 0;
      this.userBufOff = 0;
      this.userBufLen = 0;
      this.compressedBufOff = 0;
      this.compressedBufLen = 0;
      this.bytesRead = 0L;
      this.bytesWritten = 0L;
   }

   public void reset() {
      this.getLogger().debug("SDC reset()");
      this.clear();
   }

   public void end() {
      this.getLogger().debug("SDC end()");
   }

   public void reinit(Configuration conf) {
      this.getLogger().debug("SDC reinit()");
      this.clear();
   }
}
