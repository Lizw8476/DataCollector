package com.streamsets.pipeline.lib.couchbase;

import com.couchbase.client.java.PersistTo;
import com.couchbase.client.java.ReplicateTo;
import com.couchbase.client.java.document.AbstractDocument;
import com.couchbase.client.java.document.ByteArrayDocument;
import com.couchbase.client.java.document.JsonDocument;
import com.couchbase.client.java.document.json.JsonObject;
import com.couchbase.client.java.error.DocumentAlreadyExistsException;
import com.couchbase.client.java.error.DocumentDoesNotExistException;
import com.couchbase.client.java.subdoc.AsyncMutateInBuilder;
import com.couchbase.client.java.subdoc.SubdocOptionsBuilder;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.destination.couchbase.CouchbaseTargetAccessor;
import com.streamsets.pipeline.stage.destination.couchbase.CouchbaseTargetConfigBean;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;
import rx.Observable;

public class Couchbase2TargetAccessor extends Couchbase2Accessor implements CouchbaseTargetAccessor {
   private final CouchbaseTargetConfigBean config;
   private final PersistTo persistTo;
   private final ReplicateTo replicateTo;

   public Couchbase2TargetAccessor(CouchbaseTargetConfigBean config, Target.Context context) {
      super(config.connection, context);
      this.config = config;
      this.persistTo = (PersistTo)config.persistTo.get();
      this.replicateTo = (ReplicateTo)config.replicateTo.get();
   }

   public void writeRecords(List records, CouchbaseTargetAccessor.RecordWriter writer, CouchbaseTargetAccessor.ErrorRecordHandler errorRecordHandler) {
      Observable.from(records).observeOn(this.connector.getScheduler()).flatMap((record) -> {
         return this.processRecord(record, writer, errorRecordHandler);
      }).toList().toBlocking().single();
   }

   private Observable processRecord(Record record, CouchbaseTargetAccessor.RecordWriter writer, CouchbaseTargetAccessor.ErrorRecordHandler errorRecordHandler) {
      return ((Observable)writer.write(record)).onErrorResumeNext((throwable) -> {
         errorRecordHandler.handle(record, throwable);
         return Observable.empty();
      });
   }

   public OnRecordErrorException handlerCouchbaseError(Record record, Throwable exception) {
      OnRecordErrorException onRecordErrorException;
      if (exception instanceof DocumentDoesNotExistException) {
         onRecordErrorException = new OnRecordErrorException(record, Errors.COUCHBASE_26, new Object[]{exception.getMessage()});
      } else if (exception instanceof DocumentAlreadyExistsException) {
         onRecordErrorException = new OnRecordErrorException(record, Errors.COUCHBASE_49, new Object[]{exception.getMessage()});
      } else {
         onRecordErrorException = new OnRecordErrorException(record, Errors.COUCHBASE_01, new Object[]{exception.getMessage()});
      }

      return onRecordErrorException;
   }

   public boolean checkIfDocumentExists(CouchbaseLocation location, String key) {
      return (Boolean)this.connector.bucket(location.getBucket()).exists(key).toBlocking().single();
   }

   public Observable remove(CouchbaseLocation location, String key, Object content, long cas) {
      AbstractDocument doc = this.getDocFromContent(content, key, 0L, cas);
      return this.connector.bucket(location.getBucket()).remove(doc, this.persistTo, this.replicateTo).timeout(this.config.connection.couchbase.kvTimeout, TimeUnit.MILLISECONDS);
   }

   public Observable insert(CouchbaseLocation location, String key, Object content, long ttl, long cas) {
      AbstractDocument doc = this.getDocFromContent(content, key, ttl, cas);
      return this.connector.bucket(location.getBucket()).insert(doc, this.persistTo, this.replicateTo).timeout(this.config.connection.couchbase.kvTimeout, TimeUnit.MILLISECONDS);
   }

   public Observable replace(CouchbaseLocation location, String key, Object content, long ttl, long cas) {
      AbstractDocument doc = this.getDocFromContent(content, key, ttl, cas);
      return this.connector.bucket(location.getBucket()).replace(doc, this.persistTo, this.replicateTo).timeout(this.config.connection.couchbase.kvTimeout, TimeUnit.MILLISECONDS);
   }

   public Observable upsert(CouchbaseLocation location, String key, Object content, long ttl, long cas) {
      AbstractDocument doc = this.getDocFromContent(content, key, ttl, cas);
      return this.connector.bucket(location.getBucket()).upsert(doc, this.persistTo, this.replicateTo).timeout(this.config.connection.couchbase.kvTimeout, TimeUnit.MILLISECONDS);
   }

   public Observable emptyFuture() {
      return Observable.empty();
   }

   public Observable deleteSubdoc(CouchbaseLocation location, String key, String subdocPath, long ttl, long cas) {
      AsyncMutateInBuilder mutation = this.connector.bucket(location.getBucket()).mutateIn(key);
      SubdocOptionsBuilder options = (new SubdocOptionsBuilder()).createPath(true);
      return this.buildSubdocMutation(mutation.remove(subdocPath, options), ttl, cas, false);
   }

   public Observable insertSubdoc(CouchbaseLocation location, String key, String subdocPath, Object content, long ttl, long cas) {
      AsyncMutateInBuilder mutation = this.connector.bucket(location.getBucket()).mutateIn(key);
      SubdocOptionsBuilder options = (new SubdocOptionsBuilder()).createPath(true);
      return this.buildSubdocMutation(mutation.insert(subdocPath, content, options), ttl, cas, true);
   }

   public Observable replaceSubdoc(CouchbaseLocation location, String key, String subdocPath, Object content, long ttl, long cas) {
      AsyncMutateInBuilder mutation = this.connector.bucket(location.getBucket()).mutateIn(key);
      return this.buildSubdocMutation(mutation.replace(subdocPath, content), ttl, cas, false);
   }

   public Observable upsertSubdoc(CouchbaseLocation location, String key, String subdocPath, Object content, long ttl, long cas) {
      AsyncMutateInBuilder mutation = this.connector.bucket(location.getBucket()).mutateIn(key);
      SubdocOptionsBuilder options = (new SubdocOptionsBuilder()).createPath(true);
      return this.buildSubdocMutation(mutation.upsert(subdocPath, content, options), ttl, cas, true);
   }

   public Observable arrayAppendSubdoc(CouchbaseLocation location, String key, String subdocPath, Object content, long ttl, long cas) {
      AsyncMutateInBuilder mutation = this.connector.bucket(location.getBucket()).mutateIn(key);
      SubdocOptionsBuilder options = (new SubdocOptionsBuilder()).createPath(true);
      return this.buildSubdocMutation(mutation.arrayAppend(subdocPath, content, options), ttl, cas, true);
   }

   public Observable arrayPrependSubdoc(CouchbaseLocation location, String key, String subdocPath, Object content, long ttl, long cas) {
      AsyncMutateInBuilder mutation = this.connector.bucket(location.getBucket()).mutateIn(key);
      SubdocOptionsBuilder options = (new SubdocOptionsBuilder()).createPath(true);
      return this.buildSubdocMutation(mutation.arrayPrepend(subdocPath, content, options), ttl, cas, true);
   }

   public Observable arrayAddUniqueSubdoc(CouchbaseLocation location, String key, String subdocPath, Object content, long ttl, long cas) {
      AsyncMutateInBuilder mutation = this.connector.bucket(location.getBucket()).mutateIn(key);
      SubdocOptionsBuilder options = (new SubdocOptionsBuilder()).createPath(true);
      return this.buildSubdocMutation(mutation.arrayAddUnique(subdocPath, content, options), ttl, cas, true);
   }

   public Object getContent(DataFormat dataFormat, String charset, ByteArrayOutputStream baos) {
      Object content;
      if (dataFormat == DataFormat.JSON) {
         try {
            content = JsonObject.fromJson(baos.toString(charset));
         } catch (Exception var6) {
            throw new StageException(Errors.COUCHBASE_10, new Object[]{var6});
         }
      } else {
         content = baos.toByteArray();
      }

      return content;
   }

   public Object getFragContent(String charset, ByteArrayOutputStream baos, String subdocPath) {
      try {
         return JsonObject.fromJson(baos.toString(charset));
      } catch (IOException var5) {
         throw new StageException(Errors.COUCHBASE_12, new Object[]{var5});
      }
   }

   private AbstractDocument getDocFromContent(Object content, String key, long ttl, long cas) {
      Object doc;
      if (this.config.dataFormat == DataFormat.JSON) {
         try {
            doc = JsonDocument.create(key, (int)ttl, (JsonObject)content, cas);
         } catch (Exception var9) {
            throw new StageException(Errors.COUCHBASE_10, new Object[]{var9});
         }
      } else {
         doc = ByteArrayDocument.create(key, (int)ttl, (byte[])content, cas);
      }

      return (AbstractDocument)doc;
   }

   private Observable buildSubdocMutation(AsyncMutateInBuilder mutation, long ttl, long cas, boolean upsertDoc) {
      return mutation.upsertDocument(upsertDoc).withExpiry((int)ttl).withCas(cas).withDurability(this.persistTo, this.replicateTo).execute().timeout(this.config.connection.couchbase.kvTimeout, TimeUnit.MILLISECONDS);
   }
}
