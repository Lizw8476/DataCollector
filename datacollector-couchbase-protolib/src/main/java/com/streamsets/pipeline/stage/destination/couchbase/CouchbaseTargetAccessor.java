package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.couchbase.CouchbaseAccessor;
import com.streamsets.pipeline.lib.couchbase.CouchbaseLocation;
import java.io.ByteArrayOutputStream;
import java.util.List;

public interface CouchbaseTargetAccessor extends CouchbaseAccessor {
   void writeRecords(List var1, RecordWriter var2, ErrorRecordHandler var3);

   OnRecordErrorException handlerCouchbaseError(Record var1, Throwable var2);

   boolean checkIfDocumentExists(CouchbaseLocation var1, String var2);

   Object remove(CouchbaseLocation var1, String var2, Object var3, long var4);

   Object insert(CouchbaseLocation var1, String var2, Object var3, long var4, long var6);

   Object replace(CouchbaseLocation var1, String var2, Object var3, long var4, long var6);

   Object upsert(CouchbaseLocation var1, String var2, Object var3, long var4, long var6);

   Object emptyFuture();

   Object deleteSubdoc(CouchbaseLocation var1, String var2, String var3, long var4, long var6);

   Object insertSubdoc(CouchbaseLocation var1, String var2, String var3, Object var4, long var5, long var7);

   Object replaceSubdoc(CouchbaseLocation var1, String var2, String var3, Object var4, long var5, long var7);

   Object upsertSubdoc(CouchbaseLocation var1, String var2, String var3, Object var4, long var5, long var7);

   Object arrayAppendSubdoc(CouchbaseLocation var1, String var2, String var3, Object var4, long var5, long var7);

   Object arrayPrependSubdoc(CouchbaseLocation var1, String var2, String var3, Object var4, long var5, long var7);

   Object arrayAddUniqueSubdoc(CouchbaseLocation var1, String var2, String var3, Object var4, long var5, long var7);

   Object getContent(DataFormat var1, String var2, ByteArrayOutputStream var3);

   Object getFragContent(String var1, ByteArrayOutputStream var2, String var3);

   public interface ErrorRecordHandler {
      void handle(Record var1, Throwable var2);
   }

   public interface RecordWriter {
      Object write(Record var1);
   }
}
