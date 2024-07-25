package com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain;

import com.streamsets.pipeline.api.Record;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class LookupAnswer {
   private int position;
   private String query;
   private Record record;
   private boolean done = false;
   private CompletableFuture future;
   private Throwable throwable;
   private List rows = new ArrayList();

   public int getPosition() {
      return this.position;
   }

   public void setPosition(int position) {
      this.position = position;
   }

   public String getQuery() {
      return this.query;
   }

   public void setQuery(String query) {
      this.query = query;
   }

   public Record getRecord() {
      return this.record;
   }

   public void setRecord(Record record) {
      this.record = record;
   }

   public boolean isDone() {
      return this.done;
   }

   public LookupAnswer setDone(boolean done) {
      this.done = done;
      return this;
   }

   public CompletableFuture getFuture() {
      return this.future;
   }

   public LookupAnswer setFuture(CompletableFuture future) {
      this.future = future;
      return this;
   }

   public Throwable getThrowable() {
      return this.throwable;
   }

   public void setThrowable(Throwable throwable) {
      this.throwable = throwable;
   }

   public List getRows() {
      return this.rows;
   }

   public void setRows(List rows) {
      this.rows = rows;
   }

   public String toString() {
      String exception = this.throwable == null ? "<none>" : this.throwable.getClass().getSimpleName();
      return "position" + '=' + '\'' + this.position + '\'' + " - " + "query" + '=' + '\'' + this.query + '\'' + " - " + "done" + '=' + '\'' + this.done + '\'' + " - " + "throwable" + '=' + '\'' + exception + '\'' + " - " + "rows" + '=' + '\'' + this.rows.size() + '\'';
   }
}
