package com.streamsets.pipeline.lib.mongodb.atlas.bson;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.AtomicConverter;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.BsonTimestampOperations;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.DateTimeHelper;
import com.streamsets.pipeline.stage.destination.mongodb.atlas.MongoDBAtlasUniqueKey;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.RandomStringGenerator;
import org.bson.BsonInvalidOperationException;
import org.bson.Document;
import org.bson.types.BasicBSONList;
import org.bson.types.Binary;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class Converter {
   private Map mongoKeys = new HashMap();
   private Map mongoArrayPaths = new HashMap();
   private Object source;
   private Object result;
   private ConversionType conversionType;
   private Object currElement;
   private boolean converted;
   private List arrayFilters = new ArrayList();
   private static final String UNSUPPORTED_OPERATION_MSG = "BSON Converter cannot convert %s to %s";
   private static final String METHOD_INVOCATION_EXCEPTION_MSG = "%s() must be called after convert()";
   private static final String TYPE_BSON_DOCUMENT = "BSON Document";
   private static final String TYPE_STRING_MAP = "String Map";
   private static final String TYPE_FIELD = "Field";

   public static Converter getConverter() {
      return new Converter();
   }

   private Converter() {
   }

   public Converter setMongoKeys(List keys) {
      return this.setMongoKeys(keys, false);
   }

   public Converter setMongoKeys(List keys, boolean append) {
      if (!append) {
         this.mongoKeys.clear();
      }

      if (keys != null) {
         keys.forEach((key) -> {
            PathMap mongoPath = new PathMap(key.collectionPath);
            PathMap recordPath = StringUtils.isEmpty(key.recordPath) ? null : new PathMap(key.recordPath);
            this.mongoKeys.put(mongoPath.asDotNotation(), new MongoDBAtlasUniqueKey(mongoPath, recordPath));
            mongoPath.getPathElements().forEach((el) -> {
               if (el.isArray && !this.mongoArrayPaths.containsKey(el.path)) {
                  this.mongoArrayPaths.put(el.path, el);
                  this.mongoArrayPaths.put(el.expandedPath, el);
                  String test = el.expandedPath.substring(0, el.expandedPath.lastIndexOf(".$["));
                  if (!el.path.equals(test)) {
                     this.mongoArrayPaths.put(test, el);
                  }
               }

            });
         });
      }

      return this;
   }

   public Map getMongoKeys() {
      return this.mongoKeys;
   }

   public Converter from(Object fromObject) {
      this.result = null;
      this.converted = false;
      this.source = fromObject;
      return this;
   }

   public Converter to(ConversionType type) {
      this.result = null;
      this.converted = false;
      this.conversionType = type;
      return this;
   }

   public Converter element(PathMap path) {
      this.currElement = this.getElement(path);
      return this;
   }

   public Converter putArrayFilters(List arrayFilters) {
      this.arrayFilters = arrayFilters;
      return this;
   }

   public Converter convert() {
      this.converted = true;
      switch (this.conversionType) {
         case HIERARCHICAL_BSON:
            if (this.source instanceof Field) {
               this.result = this.toBson((Field)this.source);
            } else {
               this.result = this.toBson(this.source);
            }
            break;
         case DOT_NOTATION_BSON:
            this.result = this.toDotNotationBson(this.source);
            break;
         case SDC_RECORD:
            this.result = this.toField(this.source);
            break;
         case SDC_RECORD_FLAT:
            this.result = this.toFlatField(this.source);
            break;
         case SDC_ATTRIBUTE_MAP:
            this.result = this.toStringMap(this.source);
            break;
         case ENCODED_OFFSET:
            if (Objects.nonNull(this.currElement)) {
               this.result = this.toEncodedOffset(this.currElement);
            } else if (Objects.nonNull(this.source)) {
               this.result = this.toEncodedOffset(this.source);
            }
            break;
         case DECODED_OFFSET:
            if (!Objects.isNull(this.source) && this.source instanceof String) {
               this.result = this.toDecodedOffset((String)this.source);
               break;
            }

            throw new BsonInvalidOperationException("String value must be provided as .from() to get a decoded offset");
         default:
            this.converted = false;
      }

      return this;
   }

   public Document asDocument() {
      if (!this.converted) {
         throw new UnsupportedOperationException(String.format("%s() must be called after convert()", "asDocument"));
      } else if (!(this.result instanceof Document)) {
         throw new UnsupportedOperationException(String.format("BSON Converter cannot convert %s to %s", this.result.getClass().getName(), "BSON Document"));
      } else {
         return (Document)this.result;
      }
   }

   public Map asStringMap() {
      if (!this.converted) {
         throw new UnsupportedOperationException(String.format("%s() must be called after convert()", "asString"));
      } else if (this.result instanceof Map && !(this.result instanceof Document)) {
         return (Map)this.result;
      } else {
         throw new UnsupportedOperationException(String.format("BSON Converter cannot convert %s to %s", this.result.getClass().getName(), "String Map"));
      }
   }

   public Field asField() {
      if (!this.converted) {
         throw new UnsupportedOperationException(String.format("%s() must be called after convert()", "asField"));
      } else if (!(this.result instanceof Field)) {
         throw new UnsupportedOperationException(String.format("BSON Converter cannot convert %s to %s", this.result.getClass().getName(), "Field"));
      } else {
         return (Field)this.result;
      }
   }

   public Object asObject() {
      if (!this.converted) {
         throw new UnsupportedOperationException(String.format("%s() must be called after convert()", "asObject"));
      } else {
         return this.result;
      }
   }

   private Document toBson(Object fromObject) {
      if (fromObject instanceof Record) {
         return this.toBson((Record)fromObject);
      } else if (fromObject instanceof Map) {
         return this.toBson((Map)fromObject);
      } else {
         throw new UnsupportedOperationException(String.format("BSON Converter cannot convert %s to %s", Objects.requireNonNull(fromObject).getClass().getName(), "BSON Document"));
      }
   }

   private Document toBson(Record rec) throws UnsupportedOperationException {
      Object rootSdcObject = this.toBson(rec.get("/"));
      if (rootSdcObject instanceof Map) {
         Document doc = new Document();
         doc.putAll((Map)rootSdcObject);
         return doc;
      } else {
         throw new UnsupportedOperationException(String.format("BSON Converter cannot convert %s to %s", Objects.requireNonNull(rootSdcObject).getClass().getName(), "BSON Document"));
      }
   }

   private Document toBson(Map sdcMap) throws UnsupportedOperationException {
      Document doc = new Document();
      sdcMap.forEach((key, field) -> {
         doc.append(key, this.toBson(field));
      });
      return doc;
   }

   private Object toBson(Field field) throws UnsupportedOperationException {
      BsonDirectory bsonType = BsonDirectory.getEntry(field);
      return Objects.nonNull(bsonType) ? bsonType.converter.toBson(field) : this.nativeConvert(field);
   }

   private Document toDotNotationBson(Object fromObj) throws UnsupportedOperationException {
      if (fromObj instanceof Record) {
         return this.toDotNotationBson((Record)fromObj);
      } else if (fromObj instanceof Map) {
         return this.toDotNotationBson((Map)fromObj);
      } else {
         throw new UnsupportedOperationException(String.format("BSON Converter cannot convert %s to %s", Objects.requireNonNull(fromObj).getClass().getName(), "BSON Document"));
      }
   }

   private Document toDotNotationBson(Record rec) throws UnsupportedOperationException {
      Object dotNotationBson = this.toDotNotationBson(null, rec.get("/"));
      if (dotNotationBson instanceof Map) {
         Document doc = new Document();
         doc.putAll((Map)dotNotationBson);
         return doc;
      } else {
         String className = Objects.nonNull(dotNotationBson) ? dotNotationBson.getClass().getName() : "unknown class";
         throw new UnsupportedOperationException(String.format("BSON Converter cannot convert %s to %s", className, "BSON Document"));
      }
   }

   private Document toDotNotationBson(Map m) throws UnsupportedOperationException {
      Document doc = new Document();
      m.forEach((k, v) -> {
         doc.append(k, this.toDotNotationBson(null, v));
      });
      return doc;
   }

   private boolean isTheElementInTheListToUpdate(Map field) {
      Iterator var2 = this.arrayFilters.iterator();

      while(var2.hasNext()) {
         Document arrayFilter = (Document)var2.next();
         String key = (String)arrayFilter.keySet().iterator().next();
         if (key != null) {
            String[] pathKey = key.split("\\.");
            if (((Field)field.get(pathKey[pathKey.length - 1])).getValue().equals(((Document)arrayFilter.get(key)).get("$eq"))) {
               return true;
            }
         }
      }

      return false;
   }

   private Object getListReturnObject(List thisList, String prefix) {
      Object returnObj;
      Iterator var5;
      Field field;
      if (!this.arrayFilters.isEmpty()) {
         LinkedHashMap map = new LinkedHashMap();
         var5 = thisList.iterator();

         while(var5.hasNext()) {
            field = (Field)var5.next();
            Object subObject = this.toDotNotationBson(prefix, field);
            if (subObject instanceof Map) {
               if (this.isTheElementInTheListToUpdate(field.getValueAsMap())) {
                  map.putAll((Map)subObject);
               }
            } else {
               map.put(prefix, subObject);
            }
         }

         returnObj = map;
      } else {
         List newList = new ArrayList();

         LinkedHashMap map;
         for(var5 = thisList.iterator(); var5.hasNext(); newList.add(map)) {
            field = (Field)var5.next();
            map = new LinkedHashMap();
            Object subObject = this.toDotNotationBson("", field);
            if (subObject instanceof Map) {
               map.putAll((Map)subObject);
            } else {
               map.put(prefix, subObject);
            }
         }

         returnObj = newList;
      }

      return returnObj;
   }

   private Object toDotNotationBson(String prefix, Field f) throws UnsupportedOperationException {
      Object returnObj;
      switch (f.getType()) {
         case LIST:
            prefix = this.getArrayPath(prefix, !this.arrayFilters.isEmpty());
            List thisList = f.getValueAsList();
            Field.Type thisListType = ((Field)thisList.get(0)).getType();
            if (thisListType != Type.LIST_MAP && thisListType != Type.MAP) {
               returnObj = this.toBson(f);
            } else {
               returnObj = this.getListReturnObject(thisList, prefix);
            }
            break;
         case LIST_MAP:
         case MAP:
            Map returnListMap = new LinkedHashMap();
            prefix = this.getArrayPath(prefix, false);
            f.getValueAsListMap().forEach((key, val) -> {
               String path = this.join(".", prefix, key);
               Object subObject = this.toDotNotationBson(path, val);
               if (subObject instanceof Map) {
                  returnListMap.putAll((Map)subObject);
               } else {
                  returnListMap.put(path, subObject);
               }

            });
            returnObj = returnListMap;
            break;
         default:
            returnObj = this.toBson(f);
      }

      return returnObj;
   }

   private Field toField(Object convertFrom) {
      Field returnField;
      if (Objects.isNull(convertFrom)) {
         returnField = Field.create(Type.STRING, null);
      } else if (convertFrom instanceof Map) {
         Map fieldsMap = new LinkedHashMap(((Map)convertFrom).size());
         ((Map)convertFrom).forEach((k, v) -> {
            fieldsMap.put(k, this.toField(v));
         });
         returnField = Field.create(Type.LIST_MAP, fieldsMap);
      } else if (convertFrom instanceof List) {
         List bsonList = (List)convertFrom;
         List list = new ArrayList(bsonList.size());
         Iterator var5 = bsonList.iterator();

         while(var5.hasNext()) {
            Object element = var5.next();
            list.add(this.toField(element));
         }

         returnField = Field.create(Type.LIST, list);
         if (convertFrom instanceof BasicBSONList) {
            returnField.setAttribute(BsonAttributes.DATATYPE.label, BsonDirectory.BASIC_BSON_LIST.name());
         }
      } else if (BsonDirectory.isConvertible(convertFrom)) {
         returnField = BsonDirectory.getEntry(convertFrom).converter.toField();
      } else {
         returnField = this.javaTypeToField(convertFrom);
         if (Objects.isNull(returnField)) {
            returnField = Field.create(convertFrom.toString());
         }
      }

      return returnField;
   }

   private Field toFlatField(Object convertFrom) {
      LinkedHashMap flattened = this.toFlatField(null, convertFrom);
      return Field.create(flattened);
   }

   private LinkedHashMap toFlatField(String currPath, Object convertFrom) {
      LinkedHashMap fieldsMap = new LinkedHashMap();
      String prefix = Objects.nonNull(currPath) ? currPath + "." : "";
      if (convertFrom instanceof Map) {
         Iterator var5 = ((Map)convertFrom).entrySet().iterator();

         while(var5.hasNext()) {
            Map.Entry entry = (Map.Entry)var5.next();
            LinkedHashMap subItem = this.toFlatField(prefix + (String)entry.getKey(), entry.getValue());
            fieldsMap.putAll(subItem);
         }
      } else if (convertFrom instanceof List) {
         List bsonList = (List)convertFrom;
         bsonList.forEach((element) -> {
            String itemPath = String.join(".", currPath, String.valueOf(bsonList.indexOf(element)));
            LinkedHashMap subItem = this.toFlatField(itemPath, element);
            fieldsMap.putAll(subItem);
         });
      } else if (BsonDirectory.isConvertible(convertFrom)) {
         fieldsMap.put(StringUtils.chop(prefix), BsonDirectory.getConverter(convertFrom).toField());
      } else {
         fieldsMap.put(StringUtils.chop(prefix), this.javaTypeToField(convertFrom));
      }

      return fieldsMap;
   }

   private Map toStringMap(Object convertFrom) {
      return this.toStringMap(null, convertFrom);
   }

   private Map toStringMap(String name, Object convertFrom) {
      LinkedHashMap fieldsMap = new LinkedHashMap();
      AtomicConverter bsonConverter = BsonDirectory.getConverter(convertFrom);
      String stringVal;
      if (convertFrom instanceof Map) {
         stringVal = name != null ? name + "." : "";
         Iterator var6 = ((Map)convertFrom).entrySet().iterator();

         while(var6.hasNext()) {
            Map.Entry entry = (Map.Entry)var6.next();
            fieldsMap.putAll(this.toStringMap(stringVal + (String)entry.getKey(), entry.getValue()));
         }
      } else if (convertFrom instanceof List) {
         List bsonList = (List)convertFrom;
         List list = new ArrayList(bsonList.size());
         Iterator var11 = bsonList.iterator();

         while(var11.hasNext()) {
            Object element = var11.next();
            bsonConverter = BsonDirectory.getConverter(element);
            list.add(bsonConverter != null ? bsonConverter.toString(element) : this.javaTypeToString(element));
         }

         fieldsMap.put(name, "[" + String.join(",", list) + "]");
      } else if (bsonConverter instanceof BsonTimestampOperations) {
         fieldsMap.put(this.toBsonPath(name, "timestamp"), ((BsonTimestampOperations)bsonConverter).dateToString(convertFrom));
         fieldsMap.put(this.toBsonPath(name, "increment"), ((BsonTimestampOperations)bsonConverter).ordinalToString(convertFrom));
      } else if (Objects.nonNull(bsonConverter)) {
         fieldsMap.put(name, bsonConverter.toString(convertFrom));
      } else {
         stringVal = this.javaTypeToString(convertFrom);
         if (Objects.isNull(stringVal)) {
            stringVal = convertFrom.toString();
         }

         fieldsMap.put(name, stringVal);
      }

      return fieldsMap;
   }

   private String toEncodedOffset(Object offset) {
      if (Objects.isNull(offset)) {
         throw new IllegalArgumentException("toEncodedOffset input is null which cannot be processed");
      } else {
         String encodedVal = null;
         AtomicConverter bsonConverter = BsonDirectory.getConverter(offset);
         if (Objects.nonNull(bsonConverter)) {
            encodedVal = bsonConverter.encodeOffset();
         } else {
            Field f;
            try {
               f = this.toField(offset);
            } catch (UnsupportedOperationException var6) {
               throw new BsonInvalidOffsetTypeException(String.format("%s is not a valid offset field type / class", offset.getClass().getName()));
            }

            if (offset instanceof Date) {
               encodedVal = Long.toString(((Date)offset).getTime());
            }

            if (Objects.isNull(encodedVal)) {
               encodedVal = f.getValueAsString();
            }
         }

         return this.join("~!%", offset.getClass().getName(), encodedVal);
      }
   }

   private Object toDecodedOffset(String offset) {
      String[] offsetParts = offset.split("~!%");
      if (offsetParts.length < 2) {
         throw new BsonInvalidOperationException(String.format("%s is improperly encoded.  Unable to decode classname and value", offset));
      } else {
         String offsetTypeClassName = offsetParts[0];
         String offsetVal = offsetParts[1];

         try {
            Class decodeTo = Class.forName(offsetTypeClassName);
            AtomicConverter bsonConverter = BsonDirectory.getConverter(decodeTo);
            Object offsetObject;
            if (Objects.nonNull(bsonConverter)) {
               try {
                  offsetObject = bsonConverter.decodeOffset(offsetVal);
               } catch (BsonInvalidOffsetTypeException var10) {
                  throw new BsonInvalidOffsetTypeException(String.format("%s is not a valid offset field type / class", offsetTypeClassName));
               }
            } else if (decodeTo.equals(Date.class)) {
               offsetObject = this.parseDateOffset(offsetVal);
            } else {
               Constructor constructor = decodeTo.getConstructor(String.class);
               offsetObject = constructor.newInstance(offsetVal);
            }

            return offsetObject;
         } catch (IllegalAccessException | InvocationTargetException | IllegalArgumentException | InstantiationException var11) {
            throw new BsonInvalidOperationException(String.format("Unable to instantiate object for offset class type %s: %s", offsetTypeClassName, var11.getMessage()));
         } catch (ClassNotFoundException var12) {
            throw new BsonInvalidOperationException(String.format("Unable to find class for offset class type %s", offsetTypeClassName));
         } catch (NoSuchMethodException var13) {
            throw new BsonInvalidOperationException(String.format("Unable to find String constructor for offset class type %s", offsetTypeClassName));
         }
      }
   }

   private Object nativeConvert(Field field) {
      Field.Type type = field.getType();
      Object bsonObj;
      if (type.equals(Type.LIST)) {
         List list = new ArrayList();
         field.getValueAsList().forEach((x) -> {
            list.add(this.toBson(x));
         });
         bsonObj = list;
      } else if (type.equals(Type.LIST_MAP)) {
         LinkedHashMap listMap = new LinkedHashMap();
         field.getValueAsListMap().forEach((k, v) -> {
            listMap.put(k, this.toBson(v));
         });
         bsonObj = listMap;
      } else if (type.equals(Type.MAP)) {
         HashMap hashMap = new HashMap();
         field.getValueAsMap().forEach((k, v) -> {
            hashMap.put(k, this.toBson(v));
         });
         bsonObj = hashMap;
      } else {
         bsonObj = this.valueOrNull(field);
      }

      return bsonObj;
   }

   private @Nullable Object valueOrNull(@NotNull Field field) {
      Object value = null;
      if (Objects.nonNull(field.getValue())) {
         switch (field.getType()) {
            case BOOLEAN:
               value = field.getValueAsBoolean();
               break;
            case BYTE:
               value = new Binary(new byte[]{field.getValueAsByte()});
               break;
            case BYTE_ARRAY:
               value = new Binary(field.getValueAsByteArray());
               break;
            case CHAR:
               value = field.getValueAsChar();
               break;
            case DATE:
               value = field.getValueAsDate();
               break;
            case DATETIME:
               value = field.getValueAsDatetime();
               break;
            case DECIMAL:
               value = field.getValueAsDecimal();
               break;
            case DOUBLE:
               value = field.getValueAsDouble();
               break;
            case FLOAT:
               value = field.getValueAsFloat();
               break;
            case INTEGER:
               value = field.getValueAsInteger();
               break;
            case LONG:
               value = field.getValueAsLong();
               break;
            case SHORT:
               value = field.getValueAsShort();
               break;
            case STRING:
               value = field.getValueAsString();
               break;
            case TIME:
               value = field.getValueAsTime();
               break;
            case ZONED_DATETIME:
               value = field.getValueAsZonedDateTime().toInstant();
               break;
            default:
               throw new UnsupportedOperationException(String.format("BSON Converter cannot convert %s to %s", field.getType().name(), "BSON Document"));
         }
      }

      return value;
   }

   private Field javaTypeToField(Object convertFrom) {
      Field returnField = null;
      if (Objects.isNull(convertFrom)) {
         returnField = Field.create(Type.STRING, null);
      }

      if (convertFrom instanceof String) {
         returnField = Field.create(Type.STRING, (String)convertFrom);
      }

      if (convertFrom instanceof Boolean) {
         returnField = Field.create(Type.BOOLEAN, (Boolean)convertFrom);
      }

      if (convertFrom instanceof Character) {
         returnField = Field.create(Type.CHAR, (Character)convertFrom);
      }

      if (convertFrom instanceof Byte) {
         returnField = Field.create(Type.BYTE, (Byte)convertFrom);
      }

      if (convertFrom instanceof Short) {
         returnField = Field.create(Type.SHORT, (Short)convertFrom);
      }

      if (convertFrom instanceof Integer) {
         returnField = Field.create(Type.INTEGER, (Integer)convertFrom);
      }

      if (convertFrom instanceof Long) {
         returnField = Field.create(Type.LONG, (Long)convertFrom);
      }

      if (convertFrom instanceof Float) {
         returnField = Field.create(Type.FLOAT, (Float)convertFrom);
      }

      if (convertFrom instanceof Double) {
         returnField = Field.create(Type.DOUBLE, (Double)convertFrom);
      }

      if (convertFrom instanceof byte[]) {
         returnField = Field.create(Type.BYTE_ARRAY, (byte[])convertFrom);
      }

      if (convertFrom instanceof Date) {
         returnField = Field.createDate((Date)convertFrom);
      }

      if (convertFrom instanceof BigDecimal) {
         returnField = Field.create(Type.DECIMAL, (BigDecimal)convertFrom);
      }

      if (Objects.isNull(returnField)) {
         throw new UnsupportedOperationException(String.format("BSON Converter cannot convert %s to %s", convertFrom.getClass().getName(), "Field"));
      } else {
         return returnField;
      }
   }

   private String javaTypeToString(Object convertFrom) {
      if (Objects.isNull(convertFrom)) {
         throw new IllegalArgumentException(String.format("BSON Converter cannot convert %s to %s", "null object", "String"));
      } else {
         String returnString;
         if (convertFrom instanceof byte[]) {
            returnString = Base64.getEncoder().encodeToString((byte[])convertFrom);
         } else if (convertFrom instanceof BigDecimal) {
            returnString = ((BigDecimal)convertFrom).toPlainString();
         } else {
            returnString = convertFrom.toString();
         }

         return returnString;
      }
   }

   private boolean isCompatibleSdcType(Object element) {
      return element instanceof String || element instanceof Integer || element instanceof Date || element instanceof Short || element instanceof Boolean || element instanceof Character || element instanceof Byte || element instanceof Long || element instanceof Float || element instanceof Double || element instanceof byte[] || element instanceof BigDecimal;
   }

   public Object getElement(String path) throws BsonInvalidOperationException, IllegalArgumentException {
      PathMap p = new PathMap(path);
      return this.getElement(p);
   }

   public Object getElement(PathMap path) throws BsonInvalidOperationException, IllegalArgumentException {
      if (Objects.isNull(this.source)) {
         throw new BsonInvalidOperationException("getElement cannot be called before source is initialized with .from()");
      } else if (this.source instanceof Map) {
         return this.getElement((Map)this.source, path, 0);
      } else {
         throw new IllegalArgumentException("getElement requires a Map input, not a " + this.source.getClass().getName());
      }
   }

   private Object getElement(Map doc, PathMap path, int depth) throws BsonInvalidOperationException, IllegalArgumentException {
      Object returnObject = null;
      String nextPathPart = path.getPathItem(depth);
      if (!doc.containsKey(nextPathPart)) {
         throw new BsonInvalidOperationException("Path not found at element " + nextPathPart + " for " + path.asDotNotation());
      } else {
         Object nestedElement = doc.get(nextPathPart);
         if (path.atEndOfPath(depth)) {
            returnObject = nestedElement;
         } else {
            if (!(nestedElement instanceof Map)) {
               throw new BsonInvalidOperationException("Path ended at element " + nextPathPart + " for " + path.asDotNotation());
            }

            Map var10001 = (Map)nestedElement;
            ++depth;
            returnObject = this.getElement(var10001, path, depth);
         }

         return returnObject;
      }
   }

   private String getArrayPath(String path, boolean createIfMissing) {
      PathElement arr = (PathElement)this.mongoArrayPaths.get(path);
      if (arr != null) {
         path = arr.expandedPath;
      } else if (createIfMissing) {
         String identifier = (new RandomStringGenerator.Builder()).withinRange(97, 122).build().generate(6);
         path = this.join(".", path, this.join("", "$[", identifier, "]"));
         PathMap pm = new PathMap(path);
         this.mongoArrayPaths.put(path, pm.getTerminalPathElement());
      }

      return path;
   }

   private String join(String delim, String... items) {
      return (String)Stream.of(items).filter((s) -> {
         return s != null && !s.isEmpty();
      }).collect(Collectors.joining(delim));
   }

   private String toBsonPath(String... items) {
      return BsonConstants.JOINER_BSON.join(items);
   }

   private Object parseDateOffset(String offsetVal) {
      Date offsetObject;
      try {
         offsetObject = DateTimeHelper.toDate(offsetVal);
      } catch (IllegalArgumentException var4) {
         offsetObject = new Date(Long.parseLong(offsetVal));
      }

      return offsetObject;
   }
}
