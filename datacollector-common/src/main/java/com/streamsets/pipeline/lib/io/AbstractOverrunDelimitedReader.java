package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.ext.io.CountingReader;
import java.io.IOException;
import java.io.Reader;
import org.apache.commons.io.input.ProxyReader;

public abstract class AbstractOverrunDelimitedReader extends ProxyReader {
   private static final int INVALIDATED = -2;
   private static final int UNMARKED = -1;
   private final CountingReader countingReader;
   private int markedChar = -1;
   private int readAheadLimit = 0;
   protected final int maxLine;
   protected char[] cb;
   protected int nChars;
   protected int nextChar;
   protected Character quoteChar;
   protected Character escapeChar;

   AbstractOverrunDelimitedReader(Reader reader, int maxLine, int bufferSize) {
      super(reader);
      this.countingReader = reader instanceof CountingReader ? (CountingReader)reader : null;
      this.maxLine = maxLine;
      this.cb = new char[bufferSize];
      this.quoteChar = null;
      this.escapeChar = null;
   }

   AbstractOverrunDelimitedReader(Reader reader, int maxLine, int bufferSize, char quoteChar, char escapeChar) {
      super(reader);
      this.countingReader = reader instanceof CountingReader ? (CountingReader)reader : null;
      this.maxLine = maxLine;
      this.cb = new char[bufferSize];
      this.quoteChar = quoteChar;
      this.escapeChar = escapeChar;
   }

   public long getPos() {
      return this.countingReader == null ? -1L : this.countingReader.getPos() - (long)(this.nChars - this.nextChar);
   }

   public long getCount() {
      if (this.countingReader != null) {
         return this.countingReader.getCount();
      } else {
         throw new UnsupportedOperationException("Underlying reader does not implement Countable");
      }
   }

   public long resetCount() {
      if (this.countingReader != null) {
         return this.countingReader.resetCount();
      } else {
         throw new UnsupportedOperationException("Underlying reader does not implement Countable");
      }
   }

   public void mark(int readAheadLimit) throws IOException {
      if (readAheadLimit < 0) {
         throw new IllegalArgumentException("Read-ahead limit < 0");
      } else {
         this.readAheadLimit = readAheadLimit;
         this.markedChar = this.nextChar;
      }
   }

   public void reset() throws IOException {
      if (this.markedChar < 0) {
         throw new IOException(this.markedChar == -2 ? "Mark invalid" : "Stream not marked");
      } else {
         this.nextChar = this.markedChar;
      }
   }

   protected void fill() throws IOException {
      int dst;
      int n;
      if (this.markedChar <= -1) {
         dst = 0;
      } else {
         n = this.nextChar - this.markedChar;
         if (n >= this.readAheadLimit) {
            this.markedChar = -2;
            this.readAheadLimit = 0;
            dst = 0;
         } else {
            if (this.readAheadLimit <= this.cb.length) {
               System.arraycopy(this.cb, this.markedChar, this.cb, 0, n);
               this.markedChar = 0;
               dst = n;
            } else {
               char[] ncb = new char[this.readAheadLimit];
               System.arraycopy(this.cb, this.markedChar, ncb, 0, n);
               this.cb = ncb;
               this.markedChar = 0;
               dst = n;
            }

            this.nextChar = this.nChars = n;
         }
      }

      do {
         int max = this.maxLine == -1 ? this.cb.length - dst : Math.min(this.maxLine, this.cb.length - dst);
         n = this.read(this.cb, dst, max);
      } while(n == 0);

      if (n > 0) {
         this.nChars = dst + n;
         this.nextChar = dst;
      }

   }

   protected int copyToBuffer(StringBuilder s, int initialLen, int startChar, int currentChar) {
      int overrun = 0;
      int currentSize = s.length() - initialLen;
      int readSize = currentChar - startChar;
      if (this.maxLine > -1 && currentSize + readSize > this.maxLine) {
         int adjustedReadSize = this.maxLine - currentSize;
         if (adjustedReadSize > 0) {
            s.append(this.cb, startChar, adjustedReadSize);
            overrun = readSize - adjustedReadSize;
         } else {
            overrun = readSize;
         }
      } else {
         s.append(this.cb, startChar, readSize);
      }

      return overrun;
   }

   public abstract int readLine(StringBuilder var1) throws IOException;
}
