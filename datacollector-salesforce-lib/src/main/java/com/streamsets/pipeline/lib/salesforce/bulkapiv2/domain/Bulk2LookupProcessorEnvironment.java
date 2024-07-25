package com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain;

import com.google.common.cache.Cache;
import com.sforce.soap.partner.PartnerConnection;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.salesforce.Bulk2LookupConfigBean;
import com.streamsets.pipeline.lib.salesforce.Bulk2RecordCreator;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.processor.bulk2lookup.Bulk2Seeker;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.eclipse.jetty.client.HttpClient;

public class Bulk2LookupProcessorEnvironment implements Bulk2Environment {
   private final AtomicBoolean destroyed = new AtomicBoolean(false);
   private ELEval queryEval;
   private Map fieldsDescriptors = new LinkedHashMap();
   private Cache cache;
   private CacheCleaner cacheCleaner;
   private ErrorRecordHandler errorRecordHandler;
   private Bulk2Seeker bulkSeeker;
   private Bulk2RecordCreator recordCreator;
   private PartnerConnection partnerConnection;
   private HttpClient httpClient;

   public Bulk2LookupProcessorEnvironment(Bulk2LookupConfigBean configuration) {
   }

   public AtomicBoolean getDestroyed() {
      return this.destroyed;
   }

   public ELEval getQueryEval() {
      return this.queryEval;
   }

   public void setQueryEval(ELEval queryEval) {
      this.queryEval = queryEval;
   }

   public Map getFieldsDescriptors() {
      return this.fieldsDescriptors;
   }

   public void setFieldsDescriptors(Map fieldsDescriptors) {
      this.fieldsDescriptors = fieldsDescriptors;
   }

   public Cache getCache() {
      return this.cache;
   }

   public void setCache(Cache cache) {
      this.cache = cache;
   }

   public CacheCleaner getCacheCleaner() {
      return this.cacheCleaner;
   }

   public void setCacheCleaner(CacheCleaner cacheCleaner) {
      this.cacheCleaner = cacheCleaner;
   }

   public ErrorRecordHandler getErrorRecordHandler() {
      return this.errorRecordHandler;
   }

   public void setErrorRecordHandler(ErrorRecordHandler errorRecordHandler) {
      this.errorRecordHandler = errorRecordHandler;
   }

   public Bulk2Seeker getBulkSeeker() {
      return this.bulkSeeker;
   }

   public void setBulkSeeker(Bulk2Seeker bulkSeeker) {
      this.bulkSeeker = bulkSeeker;
   }

   public Bulk2RecordCreator getRecordCreator() {
      return this.recordCreator;
   }

   public void setRecordCreator(Bulk2RecordCreator recordCreator) {
      this.recordCreator = recordCreator;
   }

   public PartnerConnection getPartnerConnection() {
      return this.partnerConnection;
   }

   public void setPartnerConnection(PartnerConnection partnerConnection) {
      this.partnerConnection = partnerConnection;
   }

   public HttpClient getHttpClient() {
      return this.httpClient;
   }

   public void setHttpClient(HttpClient httpClient) {
      this.httpClient = httpClient;
   }
}
