package com.streamsets.pipeline.stage.webclient.common.pagination.status;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import java.util.LinkedList;
import java.util.List;

public abstract class PaginatorStatus {
   private final WebClientRealm realm;
   private Record inputRecord;
   private final List outputRecords;

   public PaginatorStatus(WebClientRealm realm) {
      this.realm = realm;
      this.outputRecords = new LinkedList();
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public Record getInputRecord() {
      return this.inputRecord;
   }

   public List getOutputRecords() {
      return this.outputRecords;
   }

   public void setInputRecord(Record inputRecord) {
      this.inputRecord = inputRecord;
   }

   public abstract void flush();
}
