package com.streamsets.pipeline.stage.processor.mongodb.atlas;

import com.google.common.cache.CacheLoader;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.ConversionType;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.Converter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MongoDBAtlasLookupLoader extends CacheLoader<Document, Optional> {
   private MongoCollection mongoCollection;
   protected Converter bsonConverter;
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBAtlasLookupLoader.class);

   public MongoDBAtlasLookupLoader(MongoCollection mongoCollection, Converter bsonConverter) {
      this.mongoCollection = mongoCollection;
      this.bsonConverter = bsonConverter;
   }

   public Optional load(Document document) throws Exception {
      return this.lookupValuesForRecord(document);
   }

   Optional lookupValuesForRecord(Document doc) throws StageException {
      List lookupItems = new ArrayList();
      if (LOG.isTraceEnabled()) {
         LOG.trace("Going to lookup with: {}", doc.toJson());
      }

      FindIterable it = this.mongoCollection.find(doc);
      if (it.first() != null) {
         MongoCursor var4 = it.iterator();

         while(var4.hasNext()) {
            Document result = (Document)var4.next();
            if (LOG.isTraceEnabled()) {
               LOG.trace("Found document: {}", result.toJson());
            }

            Map fields = this.bsonConverter.from(result).to(ConversionType.SDC_RECORD).convert().asField().getValueAsMap();
            lookupItems.add(fields);
         }

         return Optional.of(lookupItems);
      } else {
         return Optional.empty();
      }
   }
}
