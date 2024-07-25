package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA;

import com.mongodb.DBRef;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.BsonAttributes;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.BsonDirectory;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.bson.types.ObjectId;

public class DBRefConverter extends AtomicConverter {
   public DBRefConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      DBRef dbRef = (DBRef)bsonObject;
      Map dbRefItems = new LinkedHashMap();
      dbRefItems.put(BsonAttributes.DATABASE.label, Field.create(dbRef.getDatabaseName()));
      dbRefItems.put(BsonAttributes.COLLECTION.label, Field.create(dbRef.getCollectionName()));
      dbRefItems.put(BsonAttributes.ID.label, BsonDirectory.getEntry(ObjectId.class).converter.toField(dbRef.getId()));
      return Field.create(Type.LIST_MAP, dbRefItems, attr);
   }

   public String toString(Object bsonObject) {
      DBRef dbRef = (DBRef)bsonObject;
      return String.join(".", dbRef.getDatabaseName(), dbRef.getCollectionName(), dbRef.getId().toString());
   }

   protected void mapFieldToBsonConversion() {
      Function convertFromMap = (field) -> {
         Map map = field.getValueAsMap();
         return this.buildDbRef(map);
      };
      this.registerBsonConverter(Type.LIST_MAP, convertFromMap);
      this.registerBsonConverter(Type.MAP, convertFromMap);
      this.registerBsonConverter(Type.STRING, (field) -> {
         return this.buildDbRef(field.getAttribute(BsonAttributes.DATABASE.label), field.getAttribute(BsonAttributes.COLLECTION.label), field.getValueAsString());
      });
   }

   private String getStringFromField(Map config, String fieldName) {
      return config.containsKey(fieldName) && ((Field)config.get(fieldName)).getType().equals(Type.STRING) ? ((Field)config.get(fieldName)).getValueAsString() : null;
   }

   private DBRef buildDbRef(Map config) {
      return this.buildDbRef(this.getStringFromField(config, BsonAttributes.DATABASE.label), this.getStringFromField(config, BsonAttributes.COLLECTION.label), this.getStringFromField(config, BsonAttributes.ID.label));
   }

   private DBRef buildDbRef(String database, String collection, String objId) {
      DBRef dbRef = null;
      BsonDirectory oidConverter = BsonDirectory.getEntry(ObjectId.class);
      if (Objects.nonNull(collection) && Objects.nonNull(objId) && Objects.nonNull(oidConverter)) {
         ObjectId oid = (ObjectId)oidConverter.converter.decodeOffset(objId);
         dbRef = Objects.nonNull(database) ? new DBRef(database, collection, oid) : new DBRef(collection, oid);
      }

      return dbRef;
   }
}
