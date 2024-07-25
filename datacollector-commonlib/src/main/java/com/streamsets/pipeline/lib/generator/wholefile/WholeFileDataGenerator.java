package com.streamsets.pipeline.lib.generator.wholefile;

import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.config.ChecksumAlgorithm;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import com.streamsets.pipeline.lib.io.fileref.FileRefUtil;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.nio.channels.WritableByteChannel;
import org.apache.commons.io.IOUtils;

final class WholeFileDataGenerator implements DataGenerator {
   private final ProtoConfigurableEntity.Context context;
   private final OutputStream outputStream;
   private final boolean includeChecksumInTheEvents;
   private final ChecksumAlgorithm checksumAlgorithm;
   private final StreamCloseEventHandler streamCloseEventHandler;

   WholeFileDataGenerator(ProtoConfigurableEntity.Context context, OutputStream os, boolean includeChecksumInTheEvents, ChecksumAlgorithm checksumAlgorithm, StreamCloseEventHandler streamCloseEventHandler) throws IOException {
      this.context = context;
      this.outputStream = os;
      this.includeChecksumInTheEvents = includeChecksumInTheEvents;
      this.checksumAlgorithm = checksumAlgorithm;
      this.streamCloseEventHandler = streamCloseEventHandler;
   }

   private void validateRecord(Record record) throws DataGeneratorException {
      try {
         FileRefUtil.validateWholeFileRecord(record);
      } catch (IllegalArgumentException var3) {
         throw new DataGeneratorException(Errors.WHOLE_FILE_GENERATOR_ERROR_0, new Object[]{var3});
      }
   }

   private AutoCloseable getReadableStream(FileRef fileRef, Class streamClass) throws IOException {
      return FileRefUtil.getReadableStream(this.context, fileRef, streamClass, this.includeChecksumInTheEvents, this.checksumAlgorithm, this.streamCloseEventHandler);
   }

   public void write(Record record) throws IOException, DataGeneratorException {
      this.validateRecord(record);
      FileRef fileRef = record.get("/fileRef").getValueAsFileRef();
      int bufferSize = fileRef.getBufferSize();
      boolean canUseDirectByteBuffer = fileRef.getSupportedStreamClasses().contains(ReadableByteChannel.class);
      if (canUseDirectByteBuffer) {
         WritableByteChannel writableByteChannel = Channels.newChannel(this.outputStream);
         ReadableByteChannel readableByteChannel = (ReadableByteChannel)this.getReadableStream(fileRef, ReadableByteChannel.class);

         try {
            ByteBuffer buffer = ByteBuffer.allocateDirect(bufferSize);

            while(readableByteChannel.read(buffer) > 0) {
               buffer.flip();

               while(buffer.hasRemaining()) {
                  writableByteChannel.write(buffer);
               }

               buffer.clear();
            }
         } catch (Throwable var12) {
            if (readableByteChannel != null) {
               try {
                  readableByteChannel.close();
               } catch (Throwable var9) {
                  var12.addSuppressed(var9);
               }
            }

            throw var12;
         }

         if (readableByteChannel != null) {
            readableByteChannel.close();
         }
      } else {
         byte[] b = new byte[bufferSize];
         InputStream stream = (InputStream)this.getReadableStream(fileRef, InputStream.class);

         try {
            IOUtils.copyLarge(stream, this.outputStream, b);
         } catch (Throwable var11) {
            if (stream != null) {
               try {
                  stream.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }
            }

            throw var11;
         }

         if (stream != null) {
            stream.close();
         }
      }

   }

   public void flush() throws IOException {
      this.outputStream.flush();
   }

   public void close() throws IOException {
      this.outputStream.close();
   }
}
