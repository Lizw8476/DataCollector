package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import java.util.List;
import java.util.Map;
import org.bson.types.BasicBSONList;
import org.bson.types.ObjectId;

public class BasicBsonListConverter extends AtomicConverter {
   public BasicBsonListConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.LIST, (BasicBSONList)bsonObject, attr);
   }

   protected void mapFieldToBsonConversion() {
      this.registerBsonConverter(Type.LIST, (field) -> {
         BasicBSONList bsonList = new BasicBSONList();
         List list = field.getValueAsList();
         list.forEach((item) -> {
            bsonList.put(String.valueOf(list.indexOf(item)), item);
         });
         return bsonList;
      });
   }
}
