package com.streamsets.datacollector.record.io;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.ext.RecordReader;
import com.streamsets.pipeline.api.ext.RecordWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RecordWriterReaderFactory {
   public static final String DATA_COLLECTOR_RECORD_FORMAT = "DATA_COLLECTOR_RECORD_FORMAT";
   private static final Logger LOG = LoggerFactory.getLogger(RecordWriterReaderFactory.class);
   private static final boolean IS_TRACE_ENABLED;

   private RecordWriterReaderFactory() {
   }

   public static RecordReader createRecordReader(InputStream is, long initialPosition, int maxObjectLen) throws IOException {
      int read = is.read();
      if (read > -1) {
         byte magicNumber = (byte)read;
         if ((magicNumber & -96) == -96) {
            RecordEncoding encoding = RecordEncoding.getEncoding(magicNumber);
            Object reader;
            switch (encoding) {
               case JSON1:
                  reader = new SdcJsonRecordReader(is, initialPosition, maxObjectLen);
                  break;
               case KRYO1:
                  reader = new KryoRecordReader(is, initialPosition);
                  break;
               default:
                  throw new RuntimeException("It cannot happen");
            }

            if (IS_TRACE_ENABLED) {
               LOG.trace("Created reader using '{}' encoding", encoding);
            }

            return (RecordReader)reader;
         } else {
            throw new IOException(String.format("Invalid magic number '0x%X'", magicNumber));
         }
      } else {
         throw new IOException("End of stream");
      }
   }

   public static RecordWriter createRecordWriter(ProtoConfigurableEntity.Context context, OutputStream os) throws IOException {
      ELVars constants = context.createELVars();
      RecordEncoding encoding = RecordEncoding.getEncoding((String)constants.getConstant("DATA_COLLECTOR_RECORD_FORMAT"));
      return createRecordWriter(encoding, os);
   }

   static RecordWriter createRecordWriter(RecordEncoding encoding, OutputStream os) throws IOException {
      Object writer;
      switch (encoding) {
         case JSON1:
            os.write(-95);
            writer = new SdcJsonRecordWriter(os);
            break;
         case KRYO1:
            os.write(-94);
            writer = new KryoRecordWriter(os);
            break;
         default:
            throw new RuntimeException("It cannot happen");
      }

      LOG.debug("Created writer using '{}' encoding", encoding);
      return (RecordWriter)writer;
   }

   static {
      IS_TRACE_ENABLED = LOG.isTraceEnabled();
   }
}
