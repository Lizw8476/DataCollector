package com.streamsets.pipeline.lib.parser;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.CreateByRef;
import com.streamsets.pipeline.lib.util.ExceptionUtils;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.Map;
import org.apache.parquet.io.InputFile;

public class WrapperDataParserFactory extends DataParserFactory {
   private final DataParserFactory factory;

   public WrapperDataParserFactory(DataParserFactory factory) {
      super(factory.getSettings());
      this.factory = factory;
   }

   public DataParser getParser(String id, byte[] data, int offset, int len) throws DataParserException {
      return new WrapperDataParser(this.factory.getParser(id, data, offset, len));
   }

   public DataParser getParser(String id, byte[] data) throws DataParserException {
      return new WrapperDataParser(this.factory.getParser(id, data));
   }

   public DataParser getParser(String id, String data) throws DataParserException {
      return new WrapperDataParser(this.factory.getParser(id, data));
   }

   public DataParser getParser(String id, Reader reader) throws DataParserException {
      return new WrapperDataParser(this.factory.getParser(id, reader));
   }

   public DataParser getParser(File file, String fileOffset) throws DataParserException {
      return new WrapperDataParser(this.factory.getParser(file, fileOffset));
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      return new WrapperDataParser(this.factory.getParser(id, is, offset));
   }

   public DataParser getParser(String id, InputFile in, String offset) throws DataParserException {
      return new WrapperDataParser(this.factory.getParser(id, in, offset));
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      return new WrapperDataParser(this.factory.getParser(id, reader, offset));
   }

   public DataParser getParser(String id, File file, String offset) throws DataParserException {
      return new WrapperDataParser(this.factory.getParser(id, file, offset));
   }

   public DataParser getParser(String id, Map metadata, FileRef fileRef) throws DataParserException {
      return new WrapperDataParser(this.factory.getParser(id, metadata, fileRef));
   }

   public void destroy() {
      this.factory.destroy();
      super.destroy();
   }

   @VisibleForTesting
   public DataParserFactory getFactory() {
      return this.factory;
   }

   private static class WrapperDataParser implements DataParser {
      private final DataParser dataParser;

      public WrapperDataParser(DataParser dataParser) {
         this.dataParser = dataParser;
      }

      public Record parse() throws IOException, DataParserException {
         try {
            return (Record)CreateByRef.call(() -> {
               return this.dataParser.parse();
            });
         } catch (Exception var2) {
            ExceptionUtils.throwUndeclared(this.normalizeException(var2));
            return null;
         }
      }

      public String getOffset() throws DataParserException, IOException {
         try {
            return this.dataParser.getOffset();
         } catch (Exception var2) {
            ExceptionUtils.throwUndeclared(this.normalizeException(var2));
            return null;
         }
      }

      public void setTruncated() {
         this.dataParser.setTruncated();
      }

      public void close() throws IOException {
         try {
            this.dataParser.close();
         } catch (Exception var2) {
            ExceptionUtils.throwUndeclared(this.normalizeException(var2));
         }

      }

      Throwable normalizeException(Throwable ex) {
         if (!(ex instanceof IOException) && !(ex instanceof DataParserException)) {
            if (((Throwable)ex).getCause() != null) {
               ex = ((Throwable)ex).getCause();
               if (!(ex instanceof IOException) && !(ex instanceof DataParserException) && ex instanceof StageException) {
                  StageException seCause = (StageException)ex;
                  ex = new DataParserException(seCause.getErrorCode(), seCause.getParams());
               }
            }

            ex = new DataParserException(Errors.DATA_PARSER_02, new Object[]{((Throwable)ex).toString(), ex});
         }

         return (Throwable)ex;
      }
   }
}
