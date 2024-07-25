package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.LogMinerRecord;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;
import net.openhft.chronicle.queue.ChronicleQueue;
import net.openhft.chronicle.queue.ExcerptAppender;
import net.openhft.chronicle.queue.ExcerptTailer;
import net.openhft.chronicle.queue.impl.single.SingleChronicleQueueBuilder;
import org.apache.commons.io.FileUtils;
import org.nustaq.serialization.FSTConfiguration;

public class LogMinerDiskQueue implements LogMinerQueue {
   public static final DateTimeFormatter format;
   private final String prefix;
   private final Path folder;
   private final ChronicleQueue queue;
   private final ExcerptAppender writer;
   private final ExcerptTailer reader;
   private final FSTConfiguration configuration;
   private int records = 0;
   private LogMinerRecord last;

   public LogMinerDiskQueue() throws IOException {
      this.prefix = "sdc-oracle-cdc-" + format.format(LocalDateTime.now()) + "-" + UUID.randomUUID().toString() + "-";
      this.folder = Files.createTempDirectory(this.prefix);
      this.queue = SingleChronicleQueueBuilder.single(this.folder.toFile()).build();
      this.writer = this.queue.acquireAppender();
      this.reader = this.queue.createTailer();
      this.configuration = FSTConfiguration.createDefaultConfiguration();
   }

   public boolean offer(LogMinerRecord logMinerRecord) throws SQLException {
      byte[] logMinerRecordSerial = this.configuration.asByteArray(logMinerRecord);
      String logMinerRecordMessage = Base64.getEncoder().encodeToString(logMinerRecordSerial);
      this.writer.writeText(logMinerRecordMessage);
      ++this.records;
      return true;
   }

   public LogMinerRecord poll() throws SQLException {
      String logMinerRecordMessage = this.reader.readText();
      if (logMinerRecordMessage != null) {
         byte[] logMinerRecordSerial = Base64.getDecoder().decode(logMinerRecordMessage);
         LogMinerRecord logMinerRecord = (LogMinerRecord)this.configuration.asObject(logMinerRecordSerial);
         return logMinerRecord;
      } else {
         return null;
      }
   }

   public void close() throws IOException, SQLException {
      this.queue.close();
      FileUtils.deleteDirectory(this.folder.toFile());
   }

   public int top() {
      return this.records;
   }

   public LogMinerRecord getLast() {
      return this.last;
   }

   public void setLast(LogMinerRecord last) {
      this.last = last;
   }

   static {
      format = DateTimeFormatter.ofPattern("yyyy.MM.dd-HH.m.ss.SSS", Locale.ENGLISH);
   }
}
