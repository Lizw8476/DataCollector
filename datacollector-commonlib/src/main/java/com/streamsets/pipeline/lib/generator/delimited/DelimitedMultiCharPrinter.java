package com.streamsets.pipeline.lib.generator.delimited;

import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import java.io.Closeable;
import java.io.Flushable;
import java.io.IOException;
import java.io.Writer;
import java.util.Iterator;

public class DelimitedMultiCharPrinter implements Flushable, Closeable {
   private final Appendable out;
   private boolean newRecord = true;
   private final DelimitedMultiCharFormat format;

   public DelimitedMultiCharPrinter(Writer out, DelimitedMultiCharFormat format) throws IOException {
      checkNotNull(out, "out");
      checkNotNull(format, "format");
      this.out = out;
      this.format = format;
      this.printHeaderAndComments();
   }

   private void printHeaderAndComments() throws IOException {
      if (this.format.getHeaderComments() != null) {
         String[] headerComments = this.format.getHeaderComments();
         int numHeaderComments = headerComments.length;

         for(int i = 0; i < numHeaderComments; ++i) {
            String headerComment = headerComments[i];
            if (headerComment != null) {
               this.printComment(headerComment);
            }
         }
      }

      if (this.format.getHeader() != null && !this.format.getSkipHeaderRecord()) {
         this.printRecord((Object[])this.format.getHeader());
      }

   }

   public void printComment(String comment) throws IOException {
      if (this.format.isCommentMarkerSet()) {
         if (!this.newRecord) {
            this.println();
         }

         this.out.append(this.format.getCommentMarker());
         this.out.append(' ');

         for(int i = 0; i < comment.length(); ++i) {
            char c = comment.charAt(i);
            switch (c) {
               case '\r':
                  if (i + 1 < comment.length() && comment.charAt(i + 1) == '\n') {
                     ++i;
                  }
               case '\n':
                  this.println();
                  this.out.append(this.format.getCommentMarker());
                  this.out.append(' ');
                  break;
               default:
                  this.out.append(c);
            }
         }

         this.println();
      }

   }

   private void printRecord(Object... values) throws IOException {
      this.format.printRecord(this.out, values);
      this.newRecord = true;
   }

   public void printRecord(Iterable values) throws IOException {
      Iterator iterator = values.iterator();

      while(iterator.hasNext()) {
         Object value = iterator.next();
         this.print(value);
      }

      this.println();
   }

   public void print(Object value) throws IOException {
      this.format.print(value, this.out, this.newRecord);
      this.newRecord = false;
   }

   public void println() throws IOException {
      this.format.println(this.out);
      this.newRecord = true;
   }

   private static void checkNotNull(Object parameter, String parameterName) {
      if (parameter == null) {
         throw new DataGeneratorException(Errors.DELIMITED_GENERATOR_09, new Object[]{parameterName});
      }
   }

   public void close() throws IOException {
      this.close(false);
   }

   public void close(boolean flush) throws IOException {
      if (flush || this.format.getAutoFlush()) {
         this.flush();
      }

      if (this.out instanceof Closeable) {
         ((Closeable)this.out).close();
      }

   }

   public void flush() throws IOException {
      if (this.out instanceof Flushable) {
         ((Flushable)this.out).flush();
      }

   }
}
