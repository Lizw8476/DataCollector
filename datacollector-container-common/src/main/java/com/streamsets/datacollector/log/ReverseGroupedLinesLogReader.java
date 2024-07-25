package com.streamsets.datacollector.log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileChannel.MapMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;

public class ReverseGroupedLinesLogReader implements AutoCloseable {
   public static final long DEFAULT_LIMIT = 70L;
   public static final Pattern DATE_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2},\\d{3}");
   private static final int BUFFER_SIZE = 8192;
   private static final int MAX_NON_INITIAL_LINE = 256;
   private final RandomAccessFile file;
   private final FileChannel channel;
   private ByteBuffer buffer;
   private ByteArrayOutputStream stream = new ByteArrayOutputStream();
   private long filePosition;
   private int bufferPosition;
   private long offset;
   private final long limit;

   public ReverseGroupedLinesLogReader(File log, long position, long limit) throws IOException {
      this.file = new RandomAccessFile(log, "r");
      this.channel = this.file.getChannel();
      this.filePosition = position == -1L ? this.file.length() : position;
      this.limit = limit;
   }

   public void close() throws IOException {
      if (this.file != null) {
         try {
            this.file.close();
         } catch (Exception var4) {
         }
      }

      if (this.channel != null) {
         try {
            this.channel.close();
         } catch (Exception var3) {
         }
      }

      if (this.stream != null) {
         try {
            this.stream.close();
         } catch (Exception var2) {
         }
      }

   }

   public LogMessages readMessages() throws IOException {
      List messages = new ArrayList();
      long counter = 0L;

      List message;
      while(counter < this.limit && !(message = this.readMessage()).isEmpty()) {
         ++counter;
         messages.addAll(message);
      }

      Collections.reverse(messages);
      return new LogMessages(this.offset, messages);
   }

   private List readMessage() throws IOException {
      List lines = new ArrayList();

      String line;
      do {
         do {
            if ((line = this.readLine()) == null) {
               return lines;
            }
         } while(StringUtils.isBlank(line));

         lines.add(line);
      } while(!DATE_PATTERN.matcher(line).find() && lines.size() <= 256);

      return lines;
   }

   private String readLine() throws IOException {
      while(true) {
         byte character;
         if (this.bufferPosition < 0) {
            if (this.filePosition == 0L) {
               if (this.stream != null && this.stream.size() != 0) {
                  String line = this.line();
                  this.stream = null;
                  return line;
               }

               return null;
            }

            long start = Math.max(this.filePosition - 8192L, 0L);
            long end = this.filePosition;
            long length = end - start;
            this.buffer = this.channel.map(MapMode.READ_ONLY, start, length);
            this.bufferPosition = (int)length;
            this.offset = end;
            this.filePosition = start;
            character = this.buffer.get(--this.bufferPosition);
            --this.offset;
            boolean flush = false;
            if (character == 13 || character == 10) {
               for(flush = true; this.bufferPosition > 0 && (character == 13 || character == 10); character = this.buffer.get(this.bufferPosition)) {
                  --this.bufferPosition;
                  --this.offset;
               }
            }

            if (character != 13 && character != 10) {
               ++this.bufferPosition;
               ++this.offset;
            }

            if (flush) {
               return this.line();
            }
         }

         boolean subtract = this.bufferPosition <= 1;

         while(this.bufferPosition-- > 0) {
            --this.offset;
            character = this.buffer.get(this.bufferPosition);
            if (character == 13 || character == 10) {
               while(this.bufferPosition > 0 && (character == 13 || character == 10)) {
                  character = this.buffer.get(--this.bufferPosition);
               }

               if (character != 13 && character != 10) {
                  ++this.bufferPosition;
               }

               return this.line();
            }

            this.stream.write(character);
         }

         if (subtract) {
            --this.offset;
         }
      }
   }

   private String line() {
      if (this.stream.size() == 0) {
         return "";
      } else {
         byte[] bytes = this.stream.toByteArray();

         for(int i = 0; i < bytes.length / 2; ++i) {
            byte b = bytes[i];
            bytes[i] = bytes[bytes.length - i - 1];
            bytes[bytes.length - i - 1] = b;
         }

         this.stream.reset();
         return new String(bytes) + '\n';
      }
   }

   public static class LogMessages {
      public final long offset;
      public final List messages;

      public LogMessages(long offset, List messages) {
         this.offset = offset;
         this.messages = messages;
      }
   }
}
