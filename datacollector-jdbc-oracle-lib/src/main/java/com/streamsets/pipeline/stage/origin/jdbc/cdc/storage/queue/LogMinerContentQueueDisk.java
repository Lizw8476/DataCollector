package com.streamsets.pipeline.stage.origin.jdbc.cdc.storage.queue;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.DatabaseLanguage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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

public class LogMinerContentQueueDisk implements LogMinerContentQueue {
   public static final DateTimeFormatter format;
   private final String prefix;
   private final Path folder;
   private final ChronicleQueue queue;
   private final ExcerptAppender writer;
   private final ExcerptTailer reader;
   private final FSTConfiguration configuration;
   private int records = 0;
   private LogMinerContent last = null;

   public LogMinerContentQueueDisk(DatabaseLanguage databaseLanguage) throws IOException {
      this.prefix = "sdc-oracle-cdc-" + databaseLanguage.name() + "-" + format.format(LocalDateTime.now()) + "-" + UUID.randomUUID().toString() + "-";
      this.folder = Files.createTempDirectory(this.prefix);
      this.queue = SingleChronicleQueueBuilder.single(this.folder.toFile()).build();
      this.writer = this.queue.acquireAppender();
      this.reader = this.queue.createTailer();
      this.configuration = FSTConfiguration.createDefaultConfiguration();
   }

   public boolean offer(LogMinerContent logMinerContent) {
      byte[] logMinerRecordSerial = this.configuration.asByteArray(logMinerContent);
      String logMinerRecordMessage = Base64.getEncoder().encodeToString(logMinerRecordSerial);
      this.writer.writeText(logMinerRecordMessage);
      ++this.records;
      return true;
   }

   public LogMinerContent poll() {
      String logMinerRecordMessage = this.reader.readText();
      if (logMinerRecordMessage != null) {
         byte[] logMinerRecordSerial = Base64.getDecoder().decode(logMinerRecordMessage);
         LogMinerContent logMinerContent = (LogMinerContent)this.configuration.asObject(logMinerRecordSerial);
         return logMinerContent;
      } else {
         return null;
      }
   }

   public void close() throws IOException {
      this.queue.close();
      FileUtils.deleteDirectory(this.folder.toFile());
   }

   public int top() {
      return this.records;
   }

   public LogMinerContent getLast() {
      return this.last;
   }

   public void setLast(LogMinerContent last) {
      this.last = last;
   }

   static {
      format = DateTimeFormatter.ofPattern("yyyy.MM.dd-HH.m.ss.SSS", Locale.ENGLISH);
   }
}
