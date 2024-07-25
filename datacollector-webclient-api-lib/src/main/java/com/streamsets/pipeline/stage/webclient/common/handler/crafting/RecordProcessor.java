package com.streamsets.pipeline.stage.webclient.common.handler.crafting;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

public abstract class RecordProcessor {
   private final WebClientRealm realm;
   protected final AtomicLong ordinal = new AtomicLong();

   protected RecordProcessor(WebClientRealm realm) {
      this.realm = realm;
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public AtomicLong getOrdinal() {
      return this.ordinal;
   }

   void processRecord(Optional inputRecord, Record outputRecord, WebClientHeaders headers) {
      this.processRecord(inputRecord, outputRecord, headers, true);
   }

   void processRecords(Optional inputRecord, List outputRecords, WebClientHeaders headers) {
      this.processRecords(inputRecord, outputRecords, headers, true);
   }

   protected void processRecord(Optional inputRecord, Record outputRecord, WebClientHeaders headers, boolean paginate) {
      long processedRecords = this.process(inputRecord, outputRecord, headers);
      if (paginate) {
         this.getRealm().getPaginatorProvider().get(inputRecord).paginateOffset(processedRecords);
      }

   }

   void processRecords(Optional inputRecord, List outputRecords, WebClientHeaders headers, boolean paginate) {
      long processedRecords = this.process(inputRecord, outputRecords, headers);
      if (paginate) {
         this.getRealm().getPaginatorProvider().get(inputRecord).paginateOffset(processedRecords);
      }

   }

   protected void transferHeaders(Record record, WebClientHeaders headers) {
      headers.getMap().forEach((k, v) -> {
         if (!v.isEmpty()) {
            record.getHeader().setAttribute(k, (String)v.get(0));
         }

      });
   }

   abstract long process(Optional var1, Record var2, WebClientHeaders var3);

   abstract long process(Optional var1, List var2, WebClientHeaders var3);
}
