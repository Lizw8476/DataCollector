package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

import com.mongodb.DBRef;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.BsonAttributes;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.BsonDirectory;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import com.streamsets.pipeline.stage.common.mongodb.atlas.MongoDBUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.bson.BsonDbPointer;
import org.bson.types.ObjectId;

public class BsonDbPointerConverter extends AtomicConverter {
   public BsonDbPointerConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      BsonDbPointer dbPointer = (BsonDbPointer)bsonObject;
      Map dbRefItems = new HashMap();
      String[] ns = MongoDBUtil.splitNamespace(dbPointer.getNamespace());
      dbRefItems.put(BsonAttributes.DATABASE.label, Field.create(ns[0]));
      if (ns.length > 1) {
         dbRefItems.put(BsonAttributes.COLLECTION.label, Field.create(ns[1]));
      }

      dbRefItems.put("id", BsonDirectory.getEntry(ObjectId.class).converter.toField(dbPointer.getId()));
      return Field.create(Type.LIST_MAP, dbRefItems, attr);
   }

   public String toString(Object bsonObject) {
      BsonDbPointer dbPointer = (BsonDbPointer)bsonObject;
      return String.join(".", dbPointer.getNamespace(), dbPointer.getId().toHexString());
   }

   protected void mapFieldToBsonConversion() {
      Function convertFromMap = (field) -> {
         DBRef dbRef = null;
         Map map = field.getValueAsMap();
         return this.buildBsonDbPointer(map);
      };
      this.registerBsonConverter(Type.LIST_MAP, convertFromMap);
      this.registerBsonConverter(Type.MAP, convertFromMap);
      this.registerBsonConverter(Type.STRING, (field) -> {
         return this.buildBsonDbPointer(field.getAttribute(BsonAttributes.DATABASE.label), field.getAttribute(BsonAttributes.COLLECTION.label), field.getValueAsString());
      });
   }

   private String getStringFromField(Map config, String fieldName) {
      return config.containsKey(fieldName) && ((Field)config.get(fieldName)).getType().equals(Type.STRING) ? ((Field)config.get(fieldName)).getValueAsString() : null;
   }

   private BsonDbPointer buildBsonDbPointer(Map config) {
      return this.buildBsonDbPointer(this.getStringFromField(config, BsonAttributes.DATABASE.label), this.getStringFromField(config, BsonAttributes.COLLECTION.label), this.getStringFromField(config, BsonAttributes.ID.label));
   }

   private BsonDbPointer buildBsonDbPointer(String database, String collection, String objId) {
      BsonDbPointer dbPointer = null;
      BsonDirectory oidConverter = BsonDirectory.getEntry(ObjectId.class);
      if (Objects.nonNull(collection) && Objects.nonNull(objId) && Objects.nonNull(oidConverter)) {
         ObjectId oid = (ObjectId)oidConverter.converter.decodeOffset(objId);
         String namespace = database != null ? String.join(".", database, collection) : collection;
         dbPointer = new BsonDbPointer(namespace, oid);
      }

      return dbPointer;
   }
}
