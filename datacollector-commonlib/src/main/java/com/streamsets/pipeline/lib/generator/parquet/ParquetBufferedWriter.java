package com.streamsets.pipeline.lib.generator.parquet;

import java.io.IOException;
import java.io.OutputStream;
import org.apache.parquet.io.OutputFile;
import org.apache.parquet.io.PositionOutputStream;

public class ParquetBufferedWriter implements OutputFile {
   private final OutputStream out;

   public ParquetBufferedWriter(OutputStream out) {
      this.out = out;
   }

   public PositionOutputStream create(long blockSizeHint) throws IOException {
      return this.createPositionOutputstream();
   }

   private PositionOutputStream createPositionOutputstream() {
      return new PositionOutputStream() {
         long pos = 0L;

         public long getPos() throws IOException {
            return this.pos;
         }

         public void flush() throws IOException {
            ParquetBufferedWriter.this.out.flush();
         }

         public void close() throws IOException {
            ParquetBufferedWriter.this.out.close();
         }

         public void write(int b) throws IOException {
            ParquetBufferedWriter.this.out.write(b);
            ++this.pos;
         }

         public void write(byte[] b, int off, int len) throws IOException {
            ParquetBufferedWriter.this.out.write(b, off, len);
            this.pos += (long)len;
         }
      };
   }

   public PositionOutputStream createOrOverwrite(long blockSizeHint) throws IOException {
      return this.createPositionOutputstream();
   }

   public boolean supportsBlockSize() {
      return false;
   }

   public long defaultBlockSize() {
      return 0L;
   }
}
