package com.streamsets.datacollector.runner;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.runner.production.ReportErrorDelegate;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.interceptor.Interceptor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ErrorSink implements ReportErrorDelegate {
   private final Map<String, List<ErrorMessage>> stageErrors = new LinkedHashMap();
   private final Map<String, List<Record>> errorRecords = new LinkedHashMap();
   private final Map<String, List<? extends Interceptor>> interceptors = new HashMap();
   private int size = 0;
   private int totalErrorRecords = 0;
   private int totalErrorMessages = 0;

   public void clear() {
      this.stageErrors.clear();
      this.errorRecords.clear();
   }

   public void reportError(String stage, ErrorMessage errorMessage) {
      this.addError(this.stageErrors, stage, errorMessage);
      ++this.totalErrorMessages;
   }

   public void registerInterceptorsForStage(String stage, List interceptors) {
      Preconditions.checkState(!this.interceptors.containsKey(stage), Utils.format("Interceptors for stage '{}' already registered", new Object[]{stage}));
      this.interceptors.put(stage, interceptors);
   }

   public void addRecord(String stage, Record errorRecord) {
      this.addError(this.errorRecords, stage, errorRecord);
      ++this.totalErrorRecords;
   }

   public Map<String, List<ErrorMessage>> getStageErrors() {
      return this.stageErrors;
   }

   public Map<String, List<Record>> getErrorRecords() {
      return this.errorRecords;
   }

   private void addError(Map map, String stage, Object error) {
      List errors = (List)map.computeIfAbsent(stage, (k) -> {
         return new ArrayList();
      });
      errors.add(error);
      ++this.size;
   }

   private  <T> List<T> getErrors(Map<String, List<T>> map, String stage) {
      List<T> errors = (List)map.get(stage);
      return errors != null ? errors : Collections.emptyList();
   }

   public List<Record> getErrorRecords(String stage) throws StageException {
      Preconditions.checkState(this.interceptors.containsKey(stage), Utils.format("No interceptors registered for stage '{}'", new Object[]{stage}));
      List<Record> records = this.getErrors(this.errorRecords, stage);
      return records.isEmpty() ? records : this.intercept(records, (List)this.interceptors.get(stage));
   }

   public List<ErrorMessage> getStageErrors(String stage) {
      return this.getErrors(this.stageErrors, stage);
   }

   public int size() {
      return this.size;
   }

   public String toString() {
      Set stages = new HashSet(this.errorRecords.keySet());
      stages.addAll(this.stageErrors.keySet());
      return Utils.format("ErrorSink[reportingInstances='{}' size='{}']", new Object[]{stages, this.size()});
   }

   public int getTotalErrorRecords() {
      return this.totalErrorRecords;
   }

   public int getTotalErrorMessages() {
      return this.totalErrorMessages;
   }

   private List<Record> intercept(List records, List interceptors) throws StageException {
      Interceptor interceptor;
      for(Iterator var3 = interceptors.iterator(); var3.hasNext(); records = interceptor.intercept(records)) {
         interceptor = (Interceptor)var3.next();
      }

      return records;
   }
}
