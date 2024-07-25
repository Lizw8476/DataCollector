package com.streamsets.datacollector.record.io;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import com.streamsets.datacollector.record.RecordImpl;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.ext.RecordReader;
import java.io.IOException;
import java.io.InputStream;
import org.apache.commons.io.IOUtils;

public class KryoRecordReader implements RecordReader {
   private final Kryo kryo = new Kryo();
   private final Input input;
   private boolean closed;

   public KryoRecordReader(InputStream inputStream, long initialPosition) throws IOException {
      IOUtils.skipFully(inputStream, initialPosition);
      this.input = new Input(inputStream);
      this.input.setTotal(initialPosition);
   }

   public String getEncoding() {
      return RecordEncoding.KRYO1.name();
   }

   public long getPosition() {
      return this.input.total();
   }

   public Record readRecord() throws IOException {
      if (this.closed) {
         throw new IOException("input has been closed");
      } else {
         return this.input.eof() ? null : (Record)this.kryo.readObject(this.input, RecordImpl.class);
      }
   }

   public void close() throws IOException {
      if (!this.closed) {
         this.closed = true;
         this.input.close();
      }

   }
}
