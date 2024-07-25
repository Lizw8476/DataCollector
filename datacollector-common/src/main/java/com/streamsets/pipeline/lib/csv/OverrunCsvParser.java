package com.streamsets.pipeline.lib.csv;

import com.streamsets.pipeline.api.ext.io.OverrunException;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.lib.util.ExceptionUtils;
import java.io.IOException;
import java.io.Reader;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;

public class OverrunCsvParser extends CsvParser {
   private boolean overrun;

   public OverrunCsvParser(Reader reader, CSVFormat format, int maxObjectLen) throws IOException {
      this(reader, format, 0L, maxObjectLen);
   }

   public OverrunCsvParser(Reader reader, CSVFormat format, long initialPosition, int maxObjectLen) throws IOException {
      this(new OverrunReader(reader, OverrunReader.getDefaultReadLimit(), false, false), format, initialPosition, 0, maxObjectLen);
   }

   public OverrunCsvParser(OverrunReader reader, CSVFormat format, long initialPosition, int skipStartLines, int maxObjectLen) throws IOException {
      super(reader, format, maxObjectLen, initialPosition, skipStartLines);
      OverrunReader countingReader = (OverrunReader)this.getReader();
      countingReader.setEnabled(true);
   }

   protected CSVRecord nextRecord() throws IOException {
      if (this.overrun) {
         throw new IOException("The parser is unusable, the underlying reader had an overrun");
      } else {
         ((OverrunReader)this.getReader()).resetCount();
         return super.nextRecord();
      }
   }

   public String[] read() throws IOException {
      try {
         return super.read();
      } catch (Exception var3) {
         OverrunException oex = (OverrunException)ExceptionUtils.findSpecificCause(var3, OverrunException.class);
         if (oex != null) {
            this.overrun = true;
            throw oex;
         } else {
            throw new IOException(var3);
         }
      }
   }
}
