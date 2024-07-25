package com.streamsets.pipeline.stage.destination.mapr.v6_0.loader;

import com.mapr.db.MapRDB;
import com.mapr.db.exceptions.DBException;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.destination.mapr.loader.MapRJsonDocumentLoader;
import com.streamsets.pipeline.stage.destination.mapr.loader.MapRJsonDocumentLoaderException;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import org.ojai.Document;
import org.ojai.exceptions.OjaiException;
import org.ojai.store.Connection;
import org.ojai.store.DocumentMutation;
import org.ojai.store.DocumentStore;
import org.ojai.store.DriverManager;
import org.ojai.store.exceptions.StoreException;

public class MapRJson6_0DocumentLoader extends MapRJsonDocumentLoader {
   private Map theStores = new HashMap();
   private Connection connection;

   protected Document createNewEmptyDocument() {
      if (this.connection == null) {
         this.startConnection();
      }

      return this.connection.newDocument();
   }

   protected Document createDocumentInternal(String jsonString) {
      if (this.connection == null) {
         this.startConnection();
      }

      return this.connection.newDocument(jsonString);
   }

   protected Document createDocumentInternal(Record record) throws IOException {
      Document doc = this.createNewEmptyDocument();
      this.getGenerator().writeRecordToDocument(doc, record);
      return doc;
   }

   protected DocumentMutation createDocumentMutationInternal() {
      if (this.connection == null) {
         this.startConnection();
      }

      return this.connection.newMutation();
   }

   protected void commitInternal(String tableName, Document document, boolean createTable) throws MapRJsonDocumentLoaderException {
      this.initTable(tableName, createTable);
      ((DocumentStore)this.theStores.get(tableName)).insert(document);
   }

   protected void commitReplaceInternal(String tableName, Document document, boolean createTable) throws MapRJsonDocumentLoaderException {
      this.initTable(tableName, createTable);
      ((DocumentStore)this.theStores.get(tableName)).insertOrReplace(document);
   }

   protected void commitMutationInternal(String tableName, String fieldPath, DocumentMutation documentMutation) throws MapRJsonDocumentLoaderException {
      this.initTable(tableName, false);
      ((DocumentStore)this.theStores.get(tableName)).update(fieldPath, documentMutation);
   }

   protected void deleteRowInternal(String tableName, String id) throws MapRJsonDocumentLoaderException {
      this.initTable(tableName, false);
      ((DocumentStore)this.theStores.get(tableName)).delete(id);
   }

   protected void flushInternal(String tableName) throws MapRJsonDocumentLoaderException {
      try {
         this.connection.getStore(tableName).flush();
      } catch (StoreException var3) {
         throw new MapRJsonDocumentLoaderException("Encountered error flushing table changes", var3);
      }
   }

   protected void closeInternal() {
      if (this.connection != null) {
         Iterator var1 = this.theStores.entrySet().iterator();

         while(var1.hasNext()) {
            Map.Entry entry = (Map.Entry)var1.next();
            ((DocumentStore)entry.getValue()).close();
         }

         this.theStores.clear();
         this.connection.close();
         this.connection = null;
      }

   }

   private void initTable(String tableName, boolean createTable) throws MapRJsonDocumentLoaderException {
      if (this.connection == null) {
         this.startConnection();
      }

      if (!this.theStores.containsKey(tableName)) {
         try {
            this.theStores.put(tableName, this.connection.getStore(tableName));
            if (((DocumentStore)this.theStores.get(tableName)).isReadOnly()) {
               throw new MapRJsonDocumentLoaderException("Cannot edit readonly table " + tableName);
            }
         } catch (OjaiException var6) {
            if (!createTable) {
               throw new MapRJsonDocumentLoaderException("MapR DB table " + tableName + " does not exist, and not configured to create", var6);
            }

            try {
               this.theStores.put(tableName, MapRDB.createTable(tableName));
            } catch (DBException var5) {
               throw new MapRJsonDocumentLoaderException("Encountered error creating table " + tableName, var5);
            }
         }

      }
   }

   private void startConnection() {
      this.connection = DriverManager.getConnection("ojai:mapr:");
   }
}
