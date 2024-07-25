package com.streamsets.pipeline.lib.generator.delimited;

import com.streamsets.pipeline.config.CsvHeader;
import java.io.IOException;
import java.io.Writer;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

public class DelimitedCharDataGenerator extends DelimitedDataGenerator {
   private final CSVFormat format;
   private final CSVPrinter printer;

   public DelimitedCharDataGenerator(Writer writer, CSVFormat format, CsvHeader header, String headerKey, String valueKey, String replaceNewLines) throws IOException {
      super(header, headerKey, valueKey, replaceNewLines);
      format = format.withHeader((String[])null);
      this.format = format;
      this.printer = new CSVPrinter(writer, format);
   }

   CSVFormat getFormat() {
      return this.format;
   }

   protected void printRecord(Iterable values) throws IOException {
      this.printer.printRecord(values);
   }

   public void flush() throws IOException {
      if (this.closed) {
         throw new IOException("generator has been closed");
      } else {
         this.printer.flush();
      }
   }

   public void close() throws IOException {
      this.closed = true;
      this.printer.close();
   }
}
