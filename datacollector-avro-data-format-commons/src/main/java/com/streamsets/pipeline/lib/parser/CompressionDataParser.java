package com.streamsets.pipeline.lib.parser;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.Compression;
import com.streamsets.pipeline.config.CompressionLibrary;
import io.airlift.compress.snappy.SnappyHadoopStreams;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileSystems;
import java.nio.file.PathMatcher;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.compress.archivers.ArchiveEntry;
import org.apache.commons.compress.archivers.ArchiveException;
import org.apache.commons.compress.archivers.ArchiveInputStream;
import org.apache.commons.compress.archivers.ArchiveStreamFactory;
import org.apache.commons.compress.compressors.CompressorException;
import org.apache.commons.compress.compressors.CompressorStreamFactory;
import org.apache.commons.io.input.ProxyInputStream;

public class CompressionDataParser extends AbstractDataParser {
   public static final String ZERO = "0";
   public static final String MINUS_ONE = "-1";
   public static final String PATH_SEPARATOR = "/";
   private static final boolean DECOMPRESS_UNTIL_EOF = true;
   private final InputStream is;
   private final String id;
   private final Compression compression;
   private final CompressionLibrary compressionLibrary;
   private final String compressionFilePattern;
   private final DataParserFactory dataParserFactory;
   private String offset;
   private DataParser parser;
   private boolean eof = false;
   private CompressionInput compressionInput;

   public CompressionDataParser(String id, InputStream is, String offset, Compression compression, CompressionLibrary compressionLibrary, String compressionFilePattern, DataParserFactory dataParserFactory) {
      this.id = id;
      this.is = is;
      this.offset = offset;
      this.compression = compression;
      this.compressionLibrary = compressionLibrary;
      this.compressionFilePattern = compressionFilePattern;
      this.dataParserFactory = dataParserFactory;
   }

   public Record parse() throws IOException, DataParserException {
      if (this.compressionInput == null) {
         if (this.offset == null || this.offset.isEmpty()) {
            this.offset = "0";
         }

         this.compressionInput = (new CompressionInputBuilder(this.compression, this.compressionLibrary, this.compressionFilePattern, this.is, this.offset)).build();
         this.offset = this.compressionInput.getStreamPosition(this.offset);
      }

      Record record = null;

      while(!this.eof && record == null) {
         if (this.parser == null) {
            InputStream nextInputStream = this.compressionInput.getNextInputStream();
            if (nextInputStream != null) {
               this.parser = this.dataParserFactory.getParser(this.id, (InputStream)(new NonClosingProxyInputStream(nextInputStream)), (String)this.offset);
            } else {
               this.eof = true;
            }
         }

         if (!this.eof) {
            String offsetBeforeRead = this.compressionInput.getStreamPosition(this.getOffset());
            record = this.parser.parse();
            if (record == null) {
               this.parser.close();
               this.parser = null;
               this.offset = "0";
            } else {
               this.compressionInput.wrapRecordHeaders(record.getHeader(), offsetBeforeRead);
            }
         }
      }

      return record;
   }

   public String getOffset() throws IOException, DataParserException {
      if (this.eof) {
         return "-1";
      } else {
         return this.parser != null ? this.compressionInput.wrapOffset(this.parser.getOffset()) : "0";
      }
   }

   public void close() throws IOException {
      if (this.parser != null) {
         this.parser.close();
         this.parser = null;
      }

      if (this.compressionInput != null) {
         this.compressionInput.close();
         this.compressionInput = null;
      }

      this.is.close();
   }

   interface CompressionInput {
      InputStream getNextInputStream() throws IOException;

      String wrapOffset(String var1) throws IOException;

      String getStreamPosition(String var1) throws IOException;

      String wrapRecordId(String var1);

      void wrapRecordHeaders(Record.Header var1, String var2);

      void close() throws IOException;
   }

   @VisibleForTesting
   static class CompressionInputBuilder {
      private final Compression compressionInputFormat;
      private final CompressionLibrary compressionLibrary;
      private final String compressedFilePattern;
      private final InputStream inputStream;
      private final String offset;

      public CompressionInputBuilder(Compression compressionInputFormat, CompressionLibrary compressionLibrary, String compressedFilePattern, InputStream inputStream, String offset) {
         this.compressionInputFormat = compressionInputFormat;
         this.compressionLibrary = compressionLibrary;
         this.compressedFilePattern = compressedFilePattern;
         this.inputStream = inputStream;
         this.offset = offset;
      }

      public CompressionInput build() throws IOException {
         if (this.compressionInputFormat != null) {
            switch (this.compressionInputFormat) {
               case NONE:
                  return new None(this.inputStream);
               case COMPRESSED_FILE:
                  return new CompressorInput(this.inputStream, this.compressionLibrary);
               case ARCHIVE:
                  return new ArchiveInput(this.compressedFilePattern, new None(this.inputStream), this.offset);
               case COMPRESSED_ARCHIVE:
                  return new ArchiveInput(this.compressedFilePattern, new CompressorInput(this.inputStream, this.compressionLibrary), this.offset);
               default:
                  throw new IllegalArgumentException();
            }
         } else {
            return new None(this.inputStream);
         }
      }

      @VisibleForTesting
      static class None implements CompressionInput {
         private InputStream inputStream;

         public None(InputStream inputStream) {
            this.inputStream = inputStream;
         }

         public String wrapOffset(String offset) {
            return offset;
         }

         public String getStreamPosition(String offset) {
            return offset;
         }

         public String wrapRecordId(String recordId) {
            return recordId;
         }

         public void wrapRecordHeaders(Record.Header header, String offset) {
         }

         public void close() {
         }

         public InputStream getNextInputStream() {
            InputStream temp = this.inputStream;
            this.inputStream = null;
            return temp;
         }
      }

      @VisibleForTesting
      static class CompressorInput implements CompressionInput {
         private InputStream inputStream;

         public CompressorInput(InputStream inputStream, CompressionLibrary compressionLibrary) throws IOException {
            BufferedInputStream bufferedInputStream = new BufferedInputStream(inputStream);
            switch (compressionLibrary) {
               case AUTODETECT:
                  try {
                     this.inputStream = (new CompressorStreamFactory(true)).createCompressorInputStream(bufferedInputStream);
                     break;
                  } catch (CompressorException var5) {
                     throw new IOException(var5);
                  }
               case SNAPPY:
                  this.inputStream = (new SnappyHadoopStreams()).createInputStream(bufferedInputStream);
                  break;
               default:
                  throw new IOException(Utils.format("Unknown compression library {}", new Object[]{compressionLibrary}));
            }

         }

         public String wrapOffset(String offset) {
            return offset;
         }

         public InputStream getNextInputStream() {
            InputStream temp = this.inputStream;
            this.inputStream = null;
            return temp;
         }

         public String getStreamPosition(String offset) {
            return offset;
         }

         public String wrapRecordId(String recordId) {
            return recordId;
         }

         public void wrapRecordHeaders(Record.Header header, String offset) {
         }

         public void close() throws IOException {
            if (this.inputStream != null) {
               this.inputStream.close();
            }

         }
      }

      @VisibleForTesting
      static class ArchiveInput implements CompressionInput {
         public static final String FILE_NAME = "fileName";
         public static final String FILE_OFFSET = "fileOffset";
         public static final String FILE_PATH_INSIDE_ARCHIVE = "filePathInsideArchive";
         public static final String FILE_NAME_INSIDE_ARCHIVE = "fileNameInsideArchive";
         public static final String FILE_OFFSET_INSIDER_ARCHIVE = "fileOffsetInsideArchive";
         private static final JsonMapper objectMapper = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");
         private final PathMatcher pathMatcher;
         private ArchiveEntry currentEntry;
         private ArchiveInputStream archiveInputStream;
         private String wrappedOffset;
         private InputStream nextInputStream;
         private CompressionInput compressionInput;

         public ArchiveInput(String compressedFilePattern, CompressionInput compressionInput, String wrappedOffset) {
            Utils.checkNotNull(compressedFilePattern, "Compressed File Pattern cannot be null");
            Utils.checkNotNull(wrappedOffset, "Offset cannot be null");
            this.pathMatcher = FileSystems.getDefault().getPathMatcher("glob:" + compressedFilePattern);
            this.wrappedOffset = wrappedOffset;
            this.compressionInput = compressionInput;
         }

         public String wrapOffset(String offset) throws IOException {
            String fileName = null;
            if (this.currentEntry != null) {
               fileName = this.currentEntry.getName();
            }

            Map archiveOffset = new HashMap();
            archiveOffset.put("fileName", fileName);
            archiveOffset.put("fileOffset", offset);
            return objectMapper.writeValueAsString(archiveOffset);
         }

         public InputStream getNextInputStream() throws IOException {
            if (this.archiveInputStream == null) {
               this.wrappedOffset = this.wrappedOffset.equals("0") ? this.wrapOffset(this.wrappedOffset) : this.wrappedOffset;
               Map archiveInputOffset = (Map)objectMapper.readValue(this.wrappedOffset, Map.class);

               try {
                  this.archiveInputStream = (new ArchiveStreamFactory()).createArchiveInputStream(new BufferedInputStream(this.compressionInput.getNextInputStream()));
               } catch (ArchiveException var3) {
                  throw new IOException(var3);
               }

               this.seekToOffset(archiveInputOffset);
               this.nextInputStream = this.archiveInputStream;
            }

            if (this.nextInputStream == null) {
               this.seekToNextEligibleEntry();
               if (this.currentEntry != null) {
                  this.nextInputStream = this.archiveInputStream;
               }
            }

            InputStream temp = this.nextInputStream;
            this.nextInputStream = null;
            return temp;
         }

         public String getStreamPosition(String offset) throws IOException {
            if ("0".equals(offset)) {
               return "0";
            } else {
               Map map = (Map)objectMapper.readValue(offset, Map.class);
               return (String)map.get("fileOffset");
            }
         }

         public String wrapRecordId(String recordId) {
            return this.currentEntry != null ? recordId + "/" + this.currentEntry.getName() : recordId;
         }

         public void wrapRecordHeaders(Record.Header header, String offset) {
            if (this.currentEntry != null) {
               String fullPathToFile = this.currentEntry.getName();
               int lastPathIndex = fullPathToFile.lastIndexOf(47);
               String fileName = fullPathToFile.substring(lastPathIndex + 1);
               String filePath = lastPathIndex != -1 ? fullPathToFile.substring(0, lastPathIndex) : "";
               header.setAttribute("filePathInsideArchive", filePath);
               header.setAttribute("fileNameInsideArchive", fileName);
               header.setAttribute("fileOffsetInsideArchive", offset);
            }

         }

         public void close() throws IOException {
            if (this.archiveInputStream != null) {
               this.archiveInputStream.close();
            }

         }

         private void seekToOffset(Map archiveInputOffset) throws IOException {
            String fileName = (String)archiveInputOffset.get("fileName");
            long longOffset = Long.parseLong((String)archiveInputOffset.get("fileOffset"));

            for(this.currentEntry = this.archiveInputStream.getNextEntry(); this.currentEntry != null; this.currentEntry = this.archiveInputStream.getNextEntry()) {
               if (this.isEligibleEntry(this.currentEntry)) {
                  if (fileName == null) {
                     break;
                  }

                  if (this.currentEntry.getName().equals(fileName)) {
                     if (longOffset == -1L) {
                        this.seekToNextEligibleEntry();
                     }
                     break;
                  }
               }
            }

         }

         private void seekToNextEligibleEntry() throws IOException {
            for(this.currentEntry = this.archiveInputStream.getNextEntry(); this.currentEntry != null && !this.isEligibleEntry(this.currentEntry); this.currentEntry = this.archiveInputStream.getNextEntry()) {
            }

         }

         private boolean isEligibleEntry(ArchiveEntry currentEntry) {
            return !currentEntry.isDirectory() && this.pathMatcher.matches(Paths.get(currentEntry.getName()));
         }
      }
   }

   static class NonClosingProxyInputStream extends ProxyInputStream {
      public NonClosingProxyInputStream(InputStream proxy) {
         super(proxy);
      }

      public void close() throws IOException {
      }
   }
}
