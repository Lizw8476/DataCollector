package com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain;

import com.sforce.soap.partner.PartnerConnection;
import com.streamsets.pipeline.lib.salesforce.Bulk2RecordCreator;
import com.streamsets.pipeline.lib.salesforce.Bulk2SourceConfigBean;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion.Bulk2SourceEventsManager;
import com.streamsets.pipeline.stage.origin.bulkapiv2.Bulk2Reader;
import java.util.concurrent.atomic.AtomicBoolean;
import org.eclipse.jetty.client.HttpClient;

public class Bulk2SourceEnvironment implements Bulk2Environment {
   private final AtomicBoolean destroyed = new AtomicBoolean(false);
   private final Bulk2SourceEventsManager eventsManager;
   private Bulk2Reader bulkReader;
   private Bulk2RecordCreator recordCreator;
   private PartnerConnection partnerConnection;
   private String sobjectType;
   private HttpClient httpClient;

   public Bulk2SourceEnvironment(Bulk2SourceConfigBean configuration) {
      this.eventsManager = new Bulk2SourceEventsManager(configuration);
   }

   public AtomicBoolean getDestroyed() {
      return this.destroyed;
   }

   public Bulk2SourceEventsManager getEventsManager() {
      return this.eventsManager;
   }

   public Bulk2Reader getBulkReader() {
      return this.bulkReader;
   }

   public void setBulkReader(Bulk2Reader bulkReader) {
      this.bulkReader = bulkReader;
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

   public String getSobjectType() {
      return this.sobjectType;
   }

   public void setSobjectType(String sobjectType) {
      this.sobjectType = sobjectType;
   }

   public HttpClient getHttpClient() {
      return this.httpClient;
   }

   public void setHttpClient(HttpClient httpClient) {
      this.httpClient = httpClient;
   }
}
