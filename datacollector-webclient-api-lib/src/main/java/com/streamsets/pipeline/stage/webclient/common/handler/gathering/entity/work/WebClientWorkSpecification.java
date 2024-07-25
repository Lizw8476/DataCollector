package com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.work;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;

public class WebClientWorkSpecification {
   private final Batch batch;
   private final Record record;

   public WebClientWorkSpecification() {
      this(null, null);
   }

   public WebClientWorkSpecification(Batch batch) {
      this(batch, null);
   }

   public WebClientWorkSpecification(Record record) {
      this(null, record);
   }

   private WebClientWorkSpecification(Batch batch, Record record) {
      this.batch = batch;
      this.record = record;
   }

   public Batch getBatch() {
      return this.batch;
   }

   public Record getRecord() {
      return this.record;
   }
}
