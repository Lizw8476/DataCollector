package com.streamsets.pipeline.lib.generator.delimited;

import com.streamsets.pipeline.config.CsvHeader;
import java.io.IOException;
import java.io.Writer;

public class DelimitedMultiCharDataGenerator extends DelimitedDataGenerator {
   private final DelimitedMultiCharPrinter printer;

   public DelimitedMultiCharDataGenerator(Writer writer, DelimitedMultiCharFormat format, CsvHeader header, String headerKey, String valueKey, String replaceNewLines) throws IOException {
      super(header, headerKey, valueKey, replaceNewLines);
      this.printer = new DelimitedMultiCharPrinter(writer, format);
   }

   protected void printRecord(Iterable values) throws IOException {
      this.printer.printRecord(values);
   }

   public void flush() throws IOException {
      if (this.closed) {
         throw new IOException("The delimited multi char data generator is already closed");
      } else {
         this.printer.flush();
      }
   }

   public void close() throws IOException {
      this.closed = true;
      this.printer.close();
   }
}
