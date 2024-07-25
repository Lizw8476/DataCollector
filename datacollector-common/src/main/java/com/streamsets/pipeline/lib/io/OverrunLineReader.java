package com.streamsets.pipeline.lib.io;

import java.io.IOException;
import java.io.Reader;

public class OverrunLineReader extends AbstractOverrunDelimitedReader {
   private boolean skipLF = false;
   private boolean markedSkipLF = false;

   OverrunLineReader(Reader reader, int maxLine, int bufferSize) {
      super(reader, maxLine, bufferSize);
   }

   public OverrunLineReader(Reader reader, int maxLine) {
      super(reader, maxLine, 16384);
   }

   public OverrunLineReader(Reader reader, int maxLine, char quoteChar, char escapeChar) {
      super(reader, maxLine, 16384, quoteChar, escapeChar);
   }

   public void mark(int readAheadLimit) throws IOException {
      super.mark(readAheadLimit);
      this.markedSkipLF = this.skipLF;
   }

   public void reset() throws IOException {
      super.reset();
      this.skipLF = this.markedSkipLF;
   }

   public int readLine(StringBuilder s) throws IOException {
      int initialLen = s.length();
      int overrun = 0;
      boolean omitLF = this.skipLF;
      boolean quote = false;

      while(true) {
         if (this.nextChar >= this.nChars) {
            this.fill();
         }

         if (this.nextChar >= this.nChars) {
            int read = s.length() - initialLen;
            if (read > 0) {
               return read + overrun;
            }

            return -1;
         }

         boolean eol = false;
         char c = 0;
         if (!quote && omitLF && this.cb[this.nextChar] == '\n') {
            ++this.nextChar;
         }

         this.skipLF = false;
         omitLF = false;

         int i;
         for(i = this.nextChar; i < this.nChars; ++i) {
            c = this.cb[i];
            boolean escaped = this.escapeChar != null && i != 0 && this.cb[i - 1] == this.escapeChar;
            if (!escaped && this.quoteChar != null && c == this.quoteChar) {
               quote = !quote;
            }

            if (!quote && (c == '\n' || c == '\r')) {
               eol = true;
               break;
            }
         }

         int startChar = this.nextChar;
         this.nextChar = i;
         if (eol) {
            overrun += this.copyToBuffer(s, initialLen, startChar, i);
            ++this.nextChar;
            if (c == '\r') {
               this.skipLF = true;
               if (this.nextChar >= this.nChars) {
                  this.fill();
               }

               if (this.nextChar < this.nChars && this.cb[this.nextChar] == '\n') {
                  ++this.nextChar;
                  this.skipLF = false;
               }
            }

            int read = s.length() - initialLen + overrun;
            return read;
         }

         overrun += this.copyToBuffer(s, initialLen, startChar, i);
      }
   }
}
