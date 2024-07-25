package com.streamsets.pipeline.stage.destination.mapr.loader;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.Set;
import org.apache.commons.lang.StringUtils;
import org.ojai.Document;
import org.ojai.store.DocumentMutation;

public abstract class MapRJsonDocumentLoader {
   private static MapRJsonDocumentLoader delegate;
   private static MapRJsonDocumentLoader testDelegate;
   private static final String TEST_DELEGATE_NAME = "com.streamsets.pipeline.stage.destination.mapr.loader.MockMapRJsonDocumentLoader";
   private RecordToMapRJsonDocumentGenerator generator;
   @VisibleForTesting
   public static boolean isTest = false;

   protected abstract Document createNewEmptyDocument();

   protected abstract Document createDocumentInternal(String var1);

   protected abstract Document createDocumentInternal(Record var1) throws IOException;

   protected abstract DocumentMutation createDocumentMutationInternal();

   protected abstract void commitInternal(String var1, Document var2, boolean var3) throws MapRJsonDocumentLoaderException;

   protected abstract void commitReplaceInternal(String var1, Document var2, boolean var3) throws MapRJsonDocumentLoaderException;

   protected abstract void commitMutationInternal(String var1, String var2, DocumentMutation var3) throws MapRJsonDocumentLoaderException;

   protected abstract void deleteRowInternal(String var1, String var2) throws MapRJsonDocumentLoaderException;

   protected abstract void flushInternal(String var1) throws MapRJsonDocumentLoaderException;

   protected abstract void closeInternal();

   protected RecordToMapRJsonDocumentGenerator getGenerator() {
      if (this.generator == null) {
         this.generator = new RecordToMapRJsonDocumentGenerator(this);
      }

      return this.generator;
   }

   public static Document createDocument(String jsonString) {
      if (isTest) {
         Preconditions.checkNotNull(testDelegate);
         return testDelegate.createDocumentInternal(jsonString);
      } else {
         Preconditions.checkNotNull(delegate);
         return delegate.createDocumentInternal(jsonString);
      }
   }

   public static Document createDocument(Record record) throws IOException {
      if (isTest) {
         Preconditions.checkNotNull(testDelegate);
         return testDelegate.createDocumentInternal(record);
      } else {
         Preconditions.checkNotNull(delegate);
         return delegate.createDocumentInternal(record);
      }
   }

   public static DocumentMutation createDocumentMutation() {
      if (isTest) {
         Preconditions.checkNotNull(testDelegate);
         return testDelegate.createDocumentMutationInternal();
      } else {
         Preconditions.checkNotNull(delegate);
         return delegate.createDocumentMutationInternal();
      }
   }

   public static void commit(String tableName, Document document, boolean createTable) throws MapRJsonDocumentLoaderException {
      if (isTest) {
         Preconditions.checkNotNull(testDelegate);
         testDelegate.commitInternal(tableName, document, createTable);
      } else {
         Preconditions.checkNotNull(delegate);
         delegate.commitInternal(tableName, document, createTable);
      }

   }

   public static void commitReplace(String tableName, Document document, boolean createTable) throws MapRJsonDocumentLoaderException {
      if (isTest) {
         Preconditions.checkNotNull(testDelegate);
         testDelegate.commitReplaceInternal(tableName, document, createTable);
      } else {
         Preconditions.checkNotNull(delegate);
         delegate.commitReplaceInternal(tableName, document, createTable);
      }

   }

   public static void commitMutation(String tableName, String fieldPath, DocumentMutation documentMutation) throws MapRJsonDocumentLoaderException {
      if (isTest) {
         Preconditions.checkNotNull(testDelegate);
         testDelegate.commitMutationInternal(tableName, fieldPath, documentMutation);
      } else {
         Preconditions.checkNotNull(delegate);
         delegate.commitMutationInternal(tableName, fieldPath, documentMutation);
      }

   }

   public static void deleteRow(String tableName, String id) throws MapRJsonDocumentLoaderException {
      if (isTest) {
         Preconditions.checkNotNull(testDelegate);
         testDelegate.deleteRowInternal(tableName, id);
      } else {
         Preconditions.checkNotNull(delegate);
         delegate.deleteRowInternal(tableName, id);
      }

   }

   public static void flush(String tableName) throws MapRJsonDocumentLoaderException {
      if (isTest) {
         Preconditions.checkNotNull(testDelegate);
         testDelegate.flushInternal(tableName);
      } else {
         Preconditions.checkNotNull(delegate);
         delegate.flushInternal(tableName);
      }

   }

   public static void close() {
      if (isTest) {
         Preconditions.checkNotNull(testDelegate);
         testDelegate.closeInternal();
      } else {
         Preconditions.checkNotNull(delegate);
         delegate.closeInternal();
      }

   }

   static {
      int count = 0;
      Set loaderClasses = new HashSet();
      Iterator var2 = ServiceLoader.load(MapRJsonDocumentLoader.class).iterator();

      while(var2.hasNext()) {
         MapRJsonDocumentLoader loader = (MapRJsonDocumentLoader)var2.next();
         String loaderName = loader.getClass().getName();
         loaderClasses.add(loaderName);
         if ("com.streamsets.pipeline.stage.destination.mapr.loader.MockMapRJsonDocumentLoader".equals(loaderName)) {
            testDelegate = loader;
         } else {
            ++count;
            delegate = loader;
         }
      }

      Utils.checkState(count == 1, Utils.format("Unexpected number of loaders, found {} instead of 1: {}", new Object[]{count, StringUtils.join(loaderClasses, ", ")}));
   }

   public static class RecordToMapRJsonDocumentGenerator {
      private MapRJsonDocumentLoader loader;

      public RecordToMapRJsonDocumentGenerator(MapRJsonDocumentLoader loader) {
         this.loader = loader;
      }

      public void writeRecordToDocument(Document doc, Record rec) throws IOException {
         this.writeFieldToDocumentRoot(doc, rec.get());
      }

      private void writeFieldToDocumentMap(Document doc, Field field, String name) throws IOException {
         if (field.getValue() == null) {
            doc.setNull(name);
         } else {
            Field f;
            switch (field.getType()) {
               case FILE_REF:
                  throw new IOException("Cannot serialize FileRef fields.");
               case MAP:
               case LIST_MAP:
                  Document newDoc = this.loader.createNewEmptyDocument();
                  Map map = field.getValueAsMap();
                  Iterator var10 = map.entrySet().iterator();

                  while(var10.hasNext()) {
                     Map.Entry fieldEntry = (Map.Entry)var10.next();
                     String fieldName = (String)fieldEntry.getKey();
                     f = (Field)fieldEntry.getValue();
                     this.writeFieldToDocumentMap(newDoc, f, fieldName);
                  }

                  doc.set(name, newDoc);
                  break;
               case LIST:
                  List listOfFields = field.getValueAsList();
                  List objsList = new ArrayList();
                  Iterator var8 = listOfFields.iterator();

                  while(var8.hasNext()) {
                     f = (Field)var8.next();
                     this.writeFieldToDocumentList(f, objsList);
                  }

                  doc.setArray(name, objsList.toArray());
                  break;
               case BOOLEAN:
                  doc.set(name, field.getValueAsBoolean());
                  break;
               case CHAR:
                  doc.set(name, String.valueOf(field.getValueAsChar()));
                  break;
               case BYTE:
                  doc.set(name, new byte[]{field.getValueAsByte()});
                  break;
               case SHORT:
                  doc.set(name, field.getValueAsShort());
                  break;
               case INTEGER:
                  doc.set(name, field.getValueAsInteger());
                  break;
               case LONG:
                  doc.set(name, field.getValueAsLong());
                  break;
               case FLOAT:
                  doc.set(name, field.getValueAsFloat());
                  break;
               case DOUBLE:
                  doc.set(name, field.getValueAsDouble());
                  break;
               case DATE:
                  doc.set(name, field.getValueAsDate().getTime());
                  break;
               case DATETIME:
                  doc.set(name, field.getValueAsDatetime().getTime());
                  break;
               case TIME:
                  doc.set(name, field.getValueAsTime().getTime());
                  break;
               case DECIMAL:
                  doc.set(name, field.getValueAsDecimal());
                  break;
               case STRING:
               case ZONED_DATETIME:
                  doc.set(name, field.getValueAsString());
                  break;
               case BYTE_ARRAY:
                  doc.set(name, field.getValueAsByteArray());
                  break;
               default:
                  throw new IllegalStateException(String.format("Unrecognized field type (%s) in field: %s", field.getType().name(), field.toString()));
            }
         }

      }

      private void writeFieldToDocumentList(Field field, List list) throws IOException {
         if (field.getValue() == null) {
            list.add(null);
         } else {
            Field f;
            switch (field.getType()) {
               case FILE_REF:
                  throw new IOException("Cannot serialize FileRef fields.");
               case MAP:
               case LIST_MAP:
                  Document newDoc = this.loader.createNewEmptyDocument();
                  Map map = field.getValueAsMap();
                  Iterator var9 = map.entrySet().iterator();

                  while(var9.hasNext()) {
                     Map.Entry fieldEntry = (Map.Entry)var9.next();
                     String fieldName = (String)fieldEntry.getKey();
                     f = (Field)fieldEntry.getValue();
                     this.writeFieldToDocumentMap(newDoc, f, fieldName);
                  }

                  list.add(newDoc);
                  break;
               case LIST:
                  List listOfFields = field.getValueAsList();
                  List objsList = new ArrayList();
                  Iterator var7 = listOfFields.iterator();

                  while(var7.hasNext()) {
                     f = (Field)var7.next();
                     this.writeFieldToDocumentList(f, objsList);
                  }

                  list.add(objsList);
                  break;
               case BOOLEAN:
                  list.add(field.getValueAsBoolean());
                  break;
               case CHAR:
                  list.add(String.valueOf(field.getValueAsChar()));
                  break;
               case BYTE:
                  list.add(new byte[]{field.getValueAsByte()});
                  break;
               case SHORT:
                  list.add(field.getValueAsShort());
                  break;
               case INTEGER:
                  list.add(field.getValueAsInteger());
                  break;
               case LONG:
                  list.add(field.getValueAsLong());
                  break;
               case FLOAT:
                  list.add(field.getValueAsFloat());
                  break;
               case DOUBLE:
                  list.add(field.getValueAsDouble());
                  break;
               case DATE:
                  list.add(field.getValueAsDate().getTime());
                  break;
               case DATETIME:
                  list.add(field.getValueAsDatetime().getTime());
                  break;
               case TIME:
                  list.add(field.getValueAsTime().getTime());
                  break;
               case DECIMAL:
                  list.add(field.getValueAsDecimal());
                  break;
               case STRING:
               case ZONED_DATETIME:
                  list.add(field.getValueAsString());
                  break;
               case BYTE_ARRAY:
                  list.add(field.getValueAsByteArray());
                  break;
               default:
                  throw new IllegalStateException(String.format("Unrecognized field type (%s) in field: %s", field.getType().name(), field.toString()));
            }
         }

      }

      private void writeFieldToDocumentRoot(Document doc, Field field) throws IOException {
         if (field.getValue() != null) {
            switch (field.getType()) {
               case FILE_REF:
                  throw new IOException("Cannot serialize FileRef fields.");
               case MAP:
               case LIST_MAP:
                  Map map = field.getValueAsMap();
                  Iterator var4 = map.entrySet().iterator();

                  while(var4.hasNext()) {
                     Map.Entry fieldEntry = (Map.Entry)var4.next();
                     String fieldName = (String)fieldEntry.getKey();
                     Field newField = (Field)fieldEntry.getValue();
                     this.writeFieldToDocumentMap(doc, newField, fieldName);
                  }
                  break;
               case LIST:
                  throw new IllegalStateException("Wrong record format. The input record must be a MAP or LIST_MAP in order to be inserted in a MAPR JSON table.");
               case BOOLEAN:
               case CHAR:
               case BYTE:
               case SHORT:
               case INTEGER:
               case LONG:
               case FLOAT:
               case DOUBLE:
               case DATE:
               case DATETIME:
               case TIME:
               case DECIMAL:
               case STRING:
               case ZONED_DATETIME:
               case BYTE_ARRAY:
                  throw new IllegalStateException("Root record value must be a MAP a LIST_MAP.");
               default:
                  throw new IllegalStateException(String.format("Unrecognized field type (%s) in field: %s", field.getType().name(), field.toString()));
            }
         }

      }
   }
}
