package com.streamsets.pipeline.lib.parser.parquet;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.Errors;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import org.apache.parquet.io.InputFile;
import org.apache.parquet.io.SeekableInputStream;

public class ParquetBufferedReader implements InputFile {
   public static final int READ_LIMIT_MAX = 2147483638;
   private final InputStream in;
   private long length;

   public ParquetBufferedReader(InputStream in) throws IOException {
      this.in = (InputStream)(in.markSupported() ? in : new BufferedInputStream(in));
      this.length = (long)in.available();
   }

   public long getLength() throws IOException {
      return this.length;
   }

   public void setLength(long length) {
      this.length = length;
   }

   public SeekableInputStream newStream() {
      return new SeekableInputStream() {
         private long pos = 0L;
         private long markPos = 0L;

         public long getPos() {
            return this.pos;
         }

         public void seek(long newPos) throws IOException {
            long skipped;
            if (newPos > this.pos) {
               skipped = newPos - this.pos;
               if (skipped > 2147483638L) {
                  throw new DataParserException(Errors.DATA_PARSER_06, new Object[]{newPos, Utils.format("Try to buffer {} bytes. Maximum allowed is {} bytes", new Object[]{skipped, 2147483638})});
               }

               ParquetBufferedReader.this.in.mark(2147483638);
               this.markPos = this.pos;
            } else if (newPos < this.pos) {
               if (newPos < this.markPos) {
                  throw new DataParserException(Errors.DATA_PARSER_06, new Object[]{newPos, Utils.format("Minimum position is {}", new Object[]{this.markPos})});
               }

               ParquetBufferedReader.this.in.reset();
               this.pos = this.markPos;
            }

            while(this.pos < newPos) {
               skipped = ParquetBufferedReader.this.in.skip(newPos - this.pos);
               if (skipped < 1L) {
                  throw new DataParserException(Errors.DATA_PARSER_06, new Object[]{newPos, Utils.format("Skip returned {}", new Object[]{skipped})});
               }

               this.pos += skipped;
            }

            if (this.pos != newPos) {
               throw new DataParserException(Errors.DATA_PARSER_06, new Object[]{newPos});
            }
         }

         public void readFully(byte[] bytes) throws IOException {
            this.pos += (long)ParquetBufferedReader.this.in.read(bytes, 0, bytes.length);
         }

         public void readFully(byte[] bytes, int start, int len) throws IOException {
            this.pos += (long)ParquetBufferedReader.this.in.read(bytes, start, len);
         }

         public int read(ByteBuffer byteBuffer) throws IOException {
            int len = ParquetBufferedReader.this.in.read(byteBuffer.array(), byteBuffer.position(), byteBuffer.remaining());
            if (len != -1) {
               byteBuffer.position(byteBuffer.position() + len);
               this.pos += (long)len;
            }

            return len;
         }

         public void readFully(ByteBuffer byteBuffer) throws IOException {
            this.read(byteBuffer);
         }

         public int read() throws IOException {
            int res = ParquetBufferedReader.this.in.read();
            ++this.pos;
            return res;
         }
      };
   }
}
