package com.streamsets.pipeline.api.ext;

import com.streamsets.pipeline.api.Record;
import java.io.Closeable;
import java.io.IOException;

public interface RecordReader extends Closeable {
   String getEncoding();

   long getPosition();

   Record readRecord() throws IOException;
}
