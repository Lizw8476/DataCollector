package com.streamsets.pipeline.api.service.dataformats;

import com.streamsets.pipeline.api.Record;
import java.io.Closeable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public interface DataParser extends Closeable {
   Record parse() throws IOException, DataParserException;

   default List parseAll() throws IOException, DataParserException {
      List records = new ArrayList();

      Record r;
      while((r = this.parse()) != null) {
         records.add(r);
      }

      return records;
   }

   String getOffset() throws DataParserException, IOException;

   void setTruncated();

   void close() throws IOException;
}
