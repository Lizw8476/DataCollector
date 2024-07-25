package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.BsonAttributes;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.BsonInvalidOffsetTypeException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

public abstract class AtomicConverter implements BsonOperations {
   protected final Map fieldToBsonDirectory = new HashMap();
   protected final String myTypeEnum;
   protected final Class myClass;
   protected Object convertFromBson;
   protected Field convertFromField;

   protected AtomicConverter(Class myClass, String myTypeEnum) {
      this.myClass = myClass;
      this.myTypeEnum = myTypeEnum;
   }

   public boolean canConvertFrom(Field.Type type) {
      return this.fieldToBsonDirectory.containsKey(type);
   }

   public void setObject(Object o) {
      this.convertFromBson = o;
   }

   public void setField(Field field) {
      this.convertFromField = field;
   }

   public Field toField() {
      return this.toField(this.convertFromBson);
   }

   public String encodeOffset() {
      return this.encodeOffset(this.convertFromBson);
   }

   public Object toBson() {
      return this.toBson(this.convertFromField);
   }

   public Object toBson(Field field) {
      Object bson = null;
      if (this.canConvertFrom(field)) {
         bson = ((Function)this.fieldToBsonDirectory.get(field.getType())).apply(field);
      }

      return bson;
   }

   public String encodeOffset(Object offset) {
      throw new BsonInvalidOffsetTypeException(String.format("%s is not a valid offset field type / class", offset.getClass().getName()));
   }

   public Object decodeOffset(String offset) {
      throw new BsonInvalidOffsetTypeException();
   }

   protected abstract void mapFieldToBsonConversion();

   protected void registerBsonConverter(Field.Type type, Function func) {
      this.fieldToBsonDirectory.put(type, func);
   }

   protected Map initFieldHeader() {
      Map attr = new LinkedHashMap(1);
      attr.put(BsonAttributes.DATATYPE.label, this.myTypeEnum);
      return attr;
   }

   protected int headerGetOrdinal(Field field) {
      String attr = field.getAttribute(BsonAttributes.ORDINAL.label);
      int increment = Integer.parseInt(attr == null ? "1" : attr);
      if (increment == 0) {
         increment = 1;
      }

      return increment;
   }
}
