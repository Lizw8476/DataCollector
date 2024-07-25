package org.apache.hadoop.io.compress;

import java.io.IOException;
import org.slf4j.Logger;

public abstract class AbstractDecompressor implements Decompressor {
   public static final String SDC = "SDC";
   private byte[] compressedBuf = null;
   private int compressedBufLen;
   private byte[] uncompressedBuf = null;
   private int uncompressedBufOff;
   private int uncompressedBufLen;
   private byte[] userBuf = null;
   private int userBufOff = 0;
   private int userBufLen = 0;
   private boolean finished;

   protected AbstractDecompressor(int bufferSize) {
      this.compressedBuf = new byte[bufferSize];
      this.uncompressedBuf = new byte[bufferSize];
      this.getLogger().debug("SDC <init> buffer={}", bufferSize);
   }

   protected abstract Logger getLogger();

   public void setInput(byte[] b, int off, int len) {
      this.getLogger().debug("SDC setInput() len={}", len);
      if (b == null) {
         throw new NullPointerException();
      } else if (off >= 0 && len >= 0 && off <= b.length - len) {
         this.userBuf = b;
         this.userBufOff = off;
         this.userBufLen = len;
         this.setInputFromSavedData();
         this.uncompressedBufOff = 0;
         this.uncompressedBufLen = 0;
      } else {
         throw new ArrayIndexOutOfBoundsException();
      }
   }

   private void setInputFromSavedData() {
      this.getLogger().debug("SDC setInputFromSavedData()");
      this.compressedBufLen = Math.min(this.userBufLen, this.compressedBuf.length);
      System.arraycopy(this.userBuf, this.userBufOff, this.compressedBuf, 0, this.compressedBufLen);
      this.userBufOff += this.compressedBufLen;
      this.userBufLen -= this.compressedBufLen;
   }

   public boolean needsInput() {
      this.getLogger().debug("SDC needsInput()");
      if (this.uncompressedBufLen > 0) {
         return false;
      } else {
         if (this.compressedBufLen <= 0) {
            if (this.userBufLen <= 0) {
               return true;
            }

            this.setInputFromSavedData();
         }

         return false;
      }
   }

   public void setDictionary(byte[] b, int off, int len) {
   }

   public boolean needsDictionary() {
      return false;
   }

   public boolean finished() {
      boolean b = this.finished && this.uncompressedBufLen == 0;
      this.getLogger().debug("SDC finished(): {}", b);
      return b;
   }

   protected abstract int decompressBuffer(byte[] var1, int var2, byte[] var3);

   public int decompress(byte[] b, int off, int len) throws IOException {
      this.getLogger().debug("SDC decompress() len={}", len);
      if (b == null) {
         throw new NullPointerException();
      } else if (off >= 0 && len >= 0 && off <= b.length - len) {
         int n = 0;
         if (this.uncompressedBufLen > 0) {
            n = Math.min(this.uncompressedBufLen, len);
            System.arraycopy(this.uncompressedBuf, this.uncompressedBufOff, b, off, n);
            this.uncompressedBufOff += n;
            this.uncompressedBufLen -= n;
            return n;
         } else {
            if (this.compressedBufLen > 0) {
               this.uncompressedBufOff = 0;
               this.uncompressedBufLen = 0;
               n = this.decompressBuffer(this.compressedBuf, this.compressedBufLen, this.uncompressedBuf);
               this.uncompressedBufLen = n;
               this.compressedBufLen = 0;
               if (this.userBufLen <= 0) {
                  this.finished = true;
               }

               n = Math.min(n, len);
               System.arraycopy(this.uncompressedBuf, 0, b, off, n);
               this.uncompressedBufOff += n;
               this.uncompressedBufLen -= n;
            }

            return n;
         }
      } else {
         throw new ArrayIndexOutOfBoundsException();
      }
   }

   public int getRemaining() {
      this.getLogger().debug("SDC getRemaining()");
      return 0;
   }

   public void reset() {
      this.getLogger().debug("SDC reset()");
      this.finished = false;
      this.compressedBufLen = 0;
      this.userBufOff = 0;
      this.userBufLen = 0;
      this.uncompressedBufOff = 0;
      this.uncompressedBufLen = 0;
   }

   public void end() {
      this.getLogger().debug("SDC end()");
   }
}
