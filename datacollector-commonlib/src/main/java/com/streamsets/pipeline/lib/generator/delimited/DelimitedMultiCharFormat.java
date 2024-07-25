package com.streamsets.pipeline.lib.generator.delimited;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import java.io.IOException;
import java.io.Reader;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.apache.commons.csv.QuoteMode;

public class DelimitedMultiCharFormat {
   protected static final char EMPTY_SPACE = ' ';
   protected static final char NEW_LINE_SYMBOL = '\n';
   private static final char UNESCAPED_NEW_LINE_SYMBOL = 'n';
   protected static final char CARRIAGE_RETURN_SYMBOL = '\r';
   private static final char UNESCAPED_CARRIAGE_RETURN_SYMBOL = 'r';
   private final boolean allowDuplicateHeaderNames;
   private final boolean autoFlush;
   private final Character commentMarker;
   private final String delimiter;
   private final Character escapeCharacter;
   private final String[] header;
   private final String[] headerComments;
   private final String nullString;
   private final Character quoteCharacter;
   private final String quotedNullString;
   private final QuoteMode quoteMode;
   private final String recordSeparator;
   private final boolean skipHeaderRecord;
   private final boolean trailingDelimiter;
   private final boolean trim;

   public DelimitedMultiCharFormat(String delimiter, String recordSeparator, Character quoteChar, QuoteMode quoteMode, Character escape) {
      this.delimiter = delimiter;
      this.recordSeparator = recordSeparator;
      this.escapeCharacter = escape;
      this.quoteMode = quoteMode;
      this.quoteCharacter = quoteChar;
      this.nullString = null;
      this.quotedNullString = this.quoteCharacter + this.nullString + this.quoteCharacter;
      this.trailingDelimiter = false;
      this.commentMarker = null;
      this.skipHeaderRecord = false;
      this.header = null;
      this.headerComments = null;
      this.allowDuplicateHeaderNames = true;
      this.trim = false;
      this.autoFlush = false;
      this.validate();
   }

   Character getCommentMarker() {
      return this.commentMarker;
   }

   String[] getHeader() {
      return this.header != null ? (String[])this.header.clone() : null;
   }

   String[] getHeaderComments() {
      return this.headerComments != null ? (String[])this.headerComments.clone() : null;
   }

   boolean getSkipHeaderRecord() {
      return this.skipHeaderRecord;
   }

   boolean isCommentMarkerSet() {
      return this.commentMarker != null;
   }

   boolean getAutoFlush() {
      return this.autoFlush;
   }

   public void print(Object value, Appendable out, boolean newRecord) throws IOException {
      CharSequence charSequence = null;
      if (value == null) {
         if (this.nullString == null) {
            charSequence = "";
         } else if (this.quoteMode == QuoteMode.ALL) {
            charSequence = this.quotedNullString;
         } else {
            charSequence = this.nullString;
         }
      } else if (value instanceof CharSequence) {
         charSequence = (CharSequence)value;
      } else if (!(value instanceof Reader)) {
         charSequence = value.toString();
      }

      if (charSequence != null) {
         charSequence = this.trim ? this.trim((CharSequence)charSequence) : charSequence;
         this.print(value, (CharSequence)charSequence, out, newRecord);
      } else {
         this.print(value, out, newRecord);
      }

   }

   private void print(Object object, CharSequence value, Appendable out, boolean newRecord) throws IOException {
      if (!newRecord) {
         out.append(this.delimiter);
      }

      if (object == null) {
         out.append(value);
      } else if (this.quoteCharacter != null) {
         this.printWithQuotes(object, value, out, newRecord);
      } else if (this.escapeCharacter != null) {
         this.printWithEscapes(value, out);
      } else {
         out.append(value, 0, value.length());
      }

   }

   public void println(Appendable out) throws IOException {
      if (this.trailingDelimiter) {
         out.append(this.delimiter);
      }

      if (this.recordSeparator != null) {
         out.append(this.recordSeparator);
      }

   }

   public void printRecord(Appendable out, Object... values) throws IOException {
      for(int i = 0; i < values.length; ++i) {
         this.print(values[i], out, i == 0);
      }

      this.println(out);
   }

   private void printWithEscapes(CharSequence value, Appendable out) throws IOException {
      int start = 0;
      int end = value.length();

      int pos;
      for(pos = 0; pos < end; ++pos) {
         char c = value.charAt(pos);
         if (c == '\n' || c == '\r' || c == this.escapeCharacter || this.delimiter != null && this.delimiter.equals(Character.valueOf(c).toString())) {
            if (pos > start) {
               out.append(value, start, pos);
            }

            if (c == '\n') {
               c = 'n';
            } else if (c == '\r') {
               c = 'r';
            }

            out.append(this.escapeCharacter);
            out.append(c);
            start = pos + 1;
         }
      }

      if (pos > start) {
         out.append(value, start, pos);
      }

   }

   private void printWithQuotes(Object object, CharSequence value, Appendable out, boolean newRecord) throws IOException {
      boolean quote = false;
      char escapeChar = this.escapeCharacter != null ? this.escapeCharacter : this.quoteCharacter;
      QuoteMode quoteModePolicy = this.quoteMode == null ? QuoteMode.MINIMAL : this.quoteMode;
      int pos = 0;
      int end = value.length();
      int start;
      switch (quoteModePolicy) {
         case ALL:
         case ALL_NON_NULL:
            quote = true;
            break;
         case NON_NUMERIC:
            quote = !(object instanceof Number);
            break;
         case NONE:
            this.printWithEscapes(value, out);
            return;
         case MINIMAL:
            if (end == 0) {
               if (newRecord) {
                  quote = true;
               }
            } else if (value.charAt(pos) <= '#') {
               quote = true;
            } else {
               while(pos < end) {
                  start = value.charAt(pos);
                  if (start == 10 || start == 13 || start == this.quoteCharacter || this.delimiter != null && this.delimiter.equals(Character.valueOf((char)start).toString()) || start == escapeChar) {
                     quote = true;
                     break;
                  }

                  ++pos;
               }

               if (!quote) {
                  pos = end - 1;
                  if (value.charAt(pos) <= ' ') {
                     quote = true;
                  }
               }
            }
            break;
         default:
            throw new IllegalStateException(Utils.format(Errors.DELIMITED_GENERATOR_11.toString(), new Object[]{quoteModePolicy}));
      }

      if (quote) {
         out.append(this.quoteCharacter);

         for(start = 0; pos < end; ++pos) {
            char c = value.charAt(pos);
            if (c == this.quoteCharacter || c == escapeChar) {
               out.append(value, start, pos);
               out.append(escapeChar);
               start = pos;
            }
         }

         out.append(value, start, end);
         out.append(this.quoteCharacter);
      } else {
         out.append(value, 0, end);
      }

   }

   private CharSequence trim(CharSequence charSequence) {
      if (charSequence instanceof String) {
         return ((String)charSequence).trim();
      } else {
         int newInitialCharPosition = 0;
         int lastCharPosition = charSequence.length();

         int newLastCharPosition;
         for(newLastCharPosition = lastCharPosition; newInitialCharPosition < lastCharPosition && charSequence.charAt(newInitialCharPosition) <= ' '; ++newInitialCharPosition) {
         }

         while(newInitialCharPosition < newLastCharPosition && charSequence.charAt(newLastCharPosition - 1) <= ' ') {
            --newLastCharPosition;
         }

         return newInitialCharPosition == 0 && newLastCharPosition == lastCharPosition ? charSequence : charSequence.subSequence(newInitialCharPosition, newLastCharPosition);
      }
   }

   private void validate() throws DataGeneratorException {
      if (isLineBreak(this.delimiter)) {
         throw new IllegalArgumentException(Errors.DELIMITED_GENERATOR_02.toString());
      } else if (this.quoteCharacter != null && this.quoteCharacter.toString().equals(this.delimiter)) {
         throw new IllegalArgumentException(Utils.format(Errors.DELIMITED_GENERATOR_03.toString(), new Object[]{this.quoteCharacter}));
      } else if (this.escapeCharacter != null && this.escapeCharacter.toString().equals(this.delimiter)) {
         throw new IllegalArgumentException(Utils.format(Errors.DELIMITED_GENERATOR_04.toString(), new Object[]{this.escapeCharacter}));
      } else if (this.escapeCharacter == null && this.quoteMode == QuoteMode.NONE) {
         throw new IllegalArgumentException(Errors.DELIMITED_GENERATOR_08.toString());
      } else {
         if (this.commentMarker != null) {
            if (this.commentMarker.toString().equals(this.delimiter)) {
               throw new IllegalArgumentException(Utils.format(Errors.DELIMITED_GENERATOR_05.toString(), new Object[]{this.commentMarker}));
            }

            if (this.commentMarker.equals(this.quoteCharacter)) {
               throw new IllegalArgumentException(Utils.format(Errors.DELIMITED_GENERATOR_06.toString(), new Object[]{this.commentMarker}));
            }

            if (this.commentMarker.equals(this.escapeCharacter)) {
               throw new IllegalArgumentException(Utils.format(Errors.DELIMITED_GENERATOR_07.toString(), new Object[]{this.commentMarker}));
            }
         }

         if (this.header != null && !this.allowDuplicateHeaderNames) {
            Set headersRead = new HashSet();
            int numNamesInHeader = this.header.length;

            for(int i = 0; i < numNamesInHeader; ++i) {
               String headerName = this.header[i];
               if (!headersRead.add(headerName)) {
                  throw new IllegalArgumentException(Utils.format(Errors.DELIMITED_GENERATOR_10.toString(), new Object[]{headerName, Arrays.toString(this.header)}));
               }
            }
         }

      }
   }

   private static boolean isLineBreak(String s) {
      return s != null && (s.equals(Character.valueOf('\r').toString()) || s.equals(Character.valueOf('\n').toString()));
   }
}
