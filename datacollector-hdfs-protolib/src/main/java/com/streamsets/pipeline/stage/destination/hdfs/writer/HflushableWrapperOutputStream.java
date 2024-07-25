package com.streamsets.pipeline.stage.destination.hdfs.writer;

import java.io.IOException;
import org.apache.commons.io.output.ProxyOutputStream;
import org.apache.hadoop.fs.FSDataOutputStream;

public final class HflushableWrapperOutputStream extends ProxyOutputStream {
   FSDataOutputStream os;

   HflushableWrapperOutputStream(FSDataOutputStream os) {
      super(os);
      this.os = os;
   }

   public void flush() throws IOException {
      super.flush();
      this.os.hflush();
   }
}
