package com.streamsets.pipeline.stage.processor.mongodb;

import com.google.common.cache.CacheLoader;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.stage.common.mongodb.Errors;
import com.streamsets.pipeline.stage.common.mongodb.MongoDBUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MongoDBLookupLoader extends CacheLoader<Document, Optional> {
   private MongoCollection mongoCollection;
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBLookupLoader.class);

   public MongoDBLookupLoader(MongoCollection mongoCollection) {
      this.mongoCollection = mongoCollection;
   }

   public Optional load(Document key) throws Exception {
      return this.lookupValuesForRecord(key);
   }

   private Optional lookupValuesForRecord(Document doc) throws StageException {
      List lookupItems = new ArrayList();
      if (LOG.isTraceEnabled()) {
         LOG.trace("Going to lookup with:" + doc.toJson());
      }

      FindIterable it = this.mongoCollection.find(doc);
      if (it.first() != null) {
         MongoCursor ite = it.iterator();

         while(ite.hasNext()) {
            Document result = (Document)ite.next();
            if (LOG.isTraceEnabled()) {
               LOG.trace("Found document:" + result.toJson());
            }

            try {
               Map fields = MongoDBUtil.createFieldFromDocument(result);
               lookupItems.add(fields);
            } catch (IOException var7) {
               LOG.error(Errors.MONGODB_06.getMessage(), this.mongoCollection, result.toJson());
               throw new OnRecordErrorException(Errors.MONGODB_10, new Object[]{result.toJson()});
            }
         }

         return Optional.of(lookupItems);
      } else {
         return Optional.empty();
      }
   }
}
