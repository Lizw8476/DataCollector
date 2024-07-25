package com.streamsets.pipeline.lib.couchbase;

import com.couchbase.client.core.error.DocumentExistsException;
import com.couchbase.client.core.error.DocumentNotFoundException;
import com.couchbase.client.core.error.DurabilityImpossibleException;
import com.couchbase.client.core.error.ReplicaNotConfiguredException;
import com.couchbase.client.core.error.subdoc.PathInvalidException;
import com.couchbase.client.core.error.subdoc.PathNotFoundException;
import com.couchbase.client.core.msg.kv.DurabilityLevel;
import com.couchbase.client.java.codec.RawBinaryTranscoder;
import com.couchbase.client.java.json.JsonObject;
import com.couchbase.client.java.kv.ExistsResult;
import com.couchbase.client.java.kv.InsertOptions;
import com.couchbase.client.java.kv.MutateInOptions;
import com.couchbase.client.java.kv.MutateInSpec;
import com.couchbase.client.java.kv.PersistTo;
import com.couchbase.client.java.kv.RemoveOptions;
import com.couchbase.client.java.kv.ReplaceOptions;
import com.couchbase.client.java.kv.ReplicateTo;
import com.couchbase.client.java.kv.UpsertOptions;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.destination.couchbase.CouchbaseTargetAccessor;
import com.streamsets.pipeline.stage.destination.couchbase.CouchbaseTargetConfigBean;
import com.streamsets.pipeline.stage.destination.couchbase.DurabilityMethodType;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public class Couchbase3TargetAccessor extends Couchbase3Accessor implements CouchbaseTargetAccessor {
   private final CouchbaseTargetConfigBean config;
   private final boolean jsonFormat;
   private final DurabilityMethodType durabilityMethod;
   private final DurabilityLevel durabilityLevel;
   private final PersistTo persistTo;
   private final ReplicateTo replicateTo;

   Couchbase3TargetAccessor(CouchbaseTargetConfigBean config, Target.Context context) {
      super(config.connection, context);
      this.config = config;
      this.jsonFormat = config.dataFormat == DataFormat.JSON;
      this.durabilityMethod = config.durabilityMethod;
      this.durabilityLevel = (DurabilityLevel)config.durabilityLevel.get();
      this.persistTo = (PersistTo)config.persistTo.get();
      this.replicateTo = (ReplicateTo)config.replicateTo.get();
   }

   public void writeRecords(List records, CouchbaseTargetAccessor.RecordWriter writer, CouchbaseTargetAccessor.ErrorRecordHandler errorRecordHandler) {
      Flux.fromIterable(records).publishOn(this.connector.getScheduler()).flatMap((record) -> {
         return this.processRecord(record, writer, errorRecordHandler);
      }).collectList().block();
   }

   private Mono processRecord(Record record, CouchbaseTargetAccessor.RecordWriter writer, CouchbaseTargetAccessor.ErrorRecordHandler errorRecordHandler) {
      return ((Mono)writer.write(record)).onErrorResume((throwable) -> {
         errorRecordHandler.handle(record, throwable);
         return Mono.empty();
      });
   }

   public OnRecordErrorException handlerCouchbaseError(Record record, Throwable exception) {
      OnRecordErrorException onRecordErrorException;
      if (exception instanceof DocumentNotFoundException) {
         onRecordErrorException = new OnRecordErrorException(record, Errors.COUCHBASE_48, new Object[]{exception.getMessage()});
      } else if (exception instanceof DocumentExistsException) {
         onRecordErrorException = new OnRecordErrorException(record, Errors.COUCHBASE_49, new Object[]{exception.getMessage()});
      } else if (exception instanceof ReplicaNotConfiguredException) {
         onRecordErrorException = new OnRecordErrorException(record, Errors.COUCHBASE_50, new Object[]{exception.getMessage()});
      } else if (exception instanceof DurabilityImpossibleException) {
         onRecordErrorException = new OnRecordErrorException(record, Errors.COUCHBASE_51, new Object[]{exception.getMessage()});
      } else if (exception instanceof PathNotFoundException) {
         onRecordErrorException = new OnRecordErrorException(record, Errors.COUCHBASE_25, new Object[]{exception.getMessage()});
      } else if (exception instanceof PathInvalidException) {
         onRecordErrorException = new OnRecordErrorException(record, Errors.COUCHBASE_52, new Object[]{exception.getMessage()});
      } else {
         onRecordErrorException = new OnRecordErrorException(record, Errors.COUCHBASE_01, new Object[]{exception.getMessage()});
      }

      return onRecordErrorException;
   }

   public boolean checkIfDocumentExists(CouchbaseLocation location, String key) throws StageException {
      try {
         return ((ExistsResult)this.connector.getLocation(location).exists(key).get()).exists();
      } catch (ExecutionException | InterruptedException var4) {
         throw new StageException(Errors.COUCHBASE_38, new Object[]{key, var4.toString(), var4});
      }
   }

   public Mono remove(CouchbaseLocation location, String key, Object content, long cas) {
      RemoveOptions removeOptions = ((RemoveOptions)RemoveOptions.removeOptions().timeout(Duration.ofMillis(this.config.connection.couchbase.kvTimeout))).cas(cas);
      if (this.durabilityMethod.equals(DurabilityMethodType.DURABLE_WRITES)) {
         removeOptions.durability(this.durabilityLevel);
      } else {
         removeOptions.durability(this.persistTo, this.replicateTo);
      }

      return Mono.fromFuture(this.connector.getLocation(location).remove(key, removeOptions));
   }

   public Mono insert(CouchbaseLocation location, String key, Object content, long ttl, long cas) {
      InsertOptions insertOptions = (InsertOptions)InsertOptions.insertOptions().expiry(Duration.ofSeconds(ttl)).timeout(Duration.ofMillis(this.config.connection.couchbase.kvTimeout));
      if (this.durabilityMethod.equals(DurabilityMethodType.DURABLE_WRITES)) {
         insertOptions.durability(this.durabilityLevel);
      } else {
         insertOptions.durability(this.persistTo, this.replicateTo);
      }

      if (!this.jsonFormat) {
         insertOptions.transcoder(RawBinaryTranscoder.INSTANCE);
      }

      return Mono.fromFuture(this.connector.getLocation(location).insert(key, content, insertOptions));
   }

   public Mono replace(CouchbaseLocation location, String key, Object content, long ttl, long cas) {
      ReplaceOptions replaceOptions = ((ReplaceOptions)ReplaceOptions.replaceOptions().expiry(Duration.ofSeconds(ttl)).timeout(Duration.ofMillis(this.config.connection.couchbase.kvTimeout))).cas(cas);
      if (this.durabilityMethod.equals(DurabilityMethodType.DURABLE_WRITES)) {
         replaceOptions.durability(this.durabilityLevel);
      } else {
         replaceOptions.durability(this.persistTo, this.replicateTo);
      }

      if (!this.jsonFormat) {
         replaceOptions.transcoder(RawBinaryTranscoder.INSTANCE);
      }

      return Mono.fromFuture(this.connector.getLocation(location).replace(key, content, replaceOptions));
   }

   public Mono upsert(CouchbaseLocation location, String key, Object content, long ttl, long cas) {
      UpsertOptions upsertOptions = (UpsertOptions)UpsertOptions.upsertOptions().expiry(Duration.ofSeconds(ttl)).timeout(Duration.ofMillis(this.config.connection.couchbase.kvTimeout));
      if (this.durabilityMethod.equals(DurabilityMethodType.DURABLE_WRITES)) {
         upsertOptions.durability(this.durabilityLevel);
      } else {
         upsertOptions.durability(this.persistTo, this.replicateTo);
      }

      if (!this.jsonFormat) {
         upsertOptions.transcoder(RawBinaryTranscoder.INSTANCE);
      }

      return Mono.fromFuture(this.connector.getLocation(location).upsert(key, content, upsertOptions));
   }

   public Mono deleteSubdoc(CouchbaseLocation location, String key, String subdocPath, long ttl, long cas) {
      MutateInSpec mutation = MutateInSpec.remove(subdocPath);
      return this.mutateSubdoc(location, key, ttl, cas, mutation);
   }

   public Mono insertSubdoc(CouchbaseLocation location, String key, String subdocPath, Object content, long ttl, long cas) {
      MutateInSpec mutation = MutateInSpec.insert(subdocPath, content);
      return this.mutateSubdoc(location, key, ttl, cas, mutation);
   }

   public Mono replaceSubdoc(CouchbaseLocation location, String key, String subdocPath, Object content, long ttl, long cas) {
      MutateInSpec mutation = MutateInSpec.replace(subdocPath, content);
      return this.mutateSubdoc(location, key, ttl, cas, mutation);
   }

   public Mono upsertSubdoc(CouchbaseLocation location, String key, String subdocPath, Object content, long ttl, long cas) {
      MutateInSpec mutation = MutateInSpec.upsert(subdocPath, content);
      return this.mutateSubdoc(location, key, ttl, cas, mutation);
   }

   public Mono arrayAppendSubdoc(CouchbaseLocation location, String key, String subdocPath, Object content, long ttl, long cas) {
      MutateInSpec mutation = MutateInSpec.arrayAppend(subdocPath, Collections.singletonList(content)).createPath();
      return this.mutateSubdoc(location, key, ttl, cas, mutation);
   }

   public Mono arrayPrependSubdoc(CouchbaseLocation location, String key, String subdocPath, Object content, long ttl, long cas) {
      MutateInSpec mutation = MutateInSpec.arrayPrepend(subdocPath, Collections.singletonList(content)).createPath();
      return this.mutateSubdoc(location, key, ttl, cas, mutation);
   }

   public Mono arrayAddUniqueSubdoc(CouchbaseLocation location, String key, String subdocPath, Object content, long ttl, long cas) {
      MutateInSpec mutation = MutateInSpec.arrayAddUnique(subdocPath, content).createPath();
      return this.mutateSubdoc(location, key, ttl, cas, mutation);
   }

   private Mono mutateSubdoc(CouchbaseLocation location, String key, long ttl, long cas, MutateInSpec mutation) {
      List mutateInSpecs = Collections.singletonList(mutation);
      MutateInOptions mutateInOptions = ((MutateInOptions)MutateInOptions.mutateInOptions().expiry(Duration.ofSeconds(ttl)).timeout(Duration.ofMillis(this.config.connection.couchbase.kvTimeout))).cas(cas);
      if (this.durabilityMethod.equals(DurabilityMethodType.DURABLE_WRITES)) {
         mutateInOptions.durability(this.durabilityLevel);
      } else {
         mutateInOptions.durability(this.persistTo, this.replicateTo);
      }

      return Mono.fromFuture(this.connector.getLocation(location).mutateIn(key, mutateInSpecs, mutateInOptions));
   }

   public Mono emptyFuture() {
      return Mono.empty();
   }

   public Object getContent(DataFormat dataFormat, String charset, ByteArrayOutputStream baos) {
      if (dataFormat == DataFormat.JSON) {
         try {
            return JsonObject.fromJson(baos.toString(charset));
         } catch (Exception var5) {
            throw new StageException(Errors.COUCHBASE_10, new Object[]{var5});
         }
      } else {
         return baos.toByteArray();
      }
   }

   public Object getFragContent(String charset, ByteArrayOutputStream baos, String subdocPath) {
      JsonObject frag;
      try {
         frag = JsonObject.fromJson(baos.toString(charset));
      } catch (IOException var6) {
         throw new StageException(Errors.COUCHBASE_12, new Object[]{var6});
      }

      Object content;
      if (subdocPath.isEmpty()) {
         subdocPath = (String)frag.getNames().iterator().next();
         content = frag.getString(subdocPath);
      } else {
         content = frag;
      }

      return content;
   }
}
