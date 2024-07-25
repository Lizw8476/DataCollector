package com.streamsets.pipeline.lib.io;

import com.google.common.annotations.VisibleForTesting;
import java.io.IOException;
import java.io.Reader;

public class OverrunCustomDelimiterReader extends AbstractOverrunDelimitedReader {
   private final String customDelimiter;
   private final boolean includeDelimiterInTheText;

   @VisibleForTesting
   OverrunCustomDelimiterReader(Reader reader, int maxLine, int bufferSize, String customDelimiter, boolean includeDelimiterInTheText) {
      super(reader, maxLine, bufferSize);
      this.customDelimiter = customDelimiter;
      this.includeDelimiterInTheText = includeDelimiterInTheText;
   }

   public OverrunCustomDelimiterReader(Reader reader, int maxLine, String customDelimiter, boolean includeDelimiterInTheText) {
      super(reader, maxLine, 16384);
      this.customDelimiter = customDelimiter;
      this.includeDelimiterInTheText = includeDelimiterInTheText;
   }

   public OverrunCustomDelimiterReader(Reader reader, int maxLine, String customDelimiter, boolean includeDelimiterInTheText, char quoteChar, char escapeChar) {
      super(reader, maxLine, 16384, quoteChar, escapeChar);
      this.customDelimiter = customDelimiter;
      this.includeDelimiterInTheText = includeDelimiterInTheText;
   }

   public int readLine(StringBuilder s) throws IOException {
      int initialLen = s.length();
      int overrun = 0;
      int delimiterIndexToBeMatched = 0;
      boolean quoted = false;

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
         int searchIdx = this.nextChar;
         int nextPossibleMatch = -1;

         while(searchIdx < this.nChars) {
            char c = this.cb[searchIdx];
            boolean escaped = this.escapeChar != null && searchIdx != 0 && this.cb[searchIdx - 1] == this.escapeChar;
            if (this.quoteChar != null && !escaped && c == this.quoteChar) {
               quoted = !quoted;
            }

            if (!quoted) {
               if (nextPossibleMatch == -1 && searchIdx != 0 && c == this.customDelimiter.charAt(0)) {
                  nextPossibleMatch = searchIdx;
               }

               if (c == this.customDelimiter.charAt(delimiterIndexToBeMatched)) {
                  ++delimiterIndexToBeMatched;
               } else if (delimiterIndexToBeMatched > 0) {
                  delimiterIndexToBeMatched = 0;
                  if (nextPossibleMatch > 0) {
                     searchIdx = nextPossibleMatch;
                  }

                  nextPossibleMatch = -1;
               }
            }

            ++searchIdx;
            if (!quoted && delimiterIndexToBeMatched == this.customDelimiter.length()) {
               eol = true;
               delimiterIndexToBeMatched = 0;
               nextPossibleMatch = 1;
               break;
            }
         }

         int startChar = this.nextChar;
         this.nextChar = searchIdx;
         if (eol) {
            overrun += this.copyToBuffer(s, initialLen, startChar, searchIdx);
            if (!this.includeDelimiterInTheText) {
               s.setLength(s.length() - this.customDelimiter.length());
            }

            return s.length() - initialLen + overrun;
         }

         overrun += this.copyToBuffer(s, initialLen, startChar, searchIdx);
      }
   }
}
