package com.streamsets.datacollector.record;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize.Inclusion;
import com.google.common.base.Preconditions;
import com.streamsets.datacollector.util.EscapeUtil;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.FieldVisitor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.RecordField;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;

public class RecordImpl implements Record, Cloneable {
   private final HeaderImpl header;
   private Field value;
   private boolean isInitialRecord;

   private RecordImpl() {
      this.isInitialRecord = true;
      this.header = new HeaderImpl();
   }

   public RecordImpl(HeaderImpl header, Field value) {
      this.isInitialRecord = true;
      this.header = header;
      this.value = value;
   }

   public RecordImpl(String stageCreator, String recordSourceId, byte[] raw, String rawMime) {
      this.isInitialRecord = true;
      Preconditions.checkNotNull(stageCreator, "stage cannot be null");
      Preconditions.checkNotNull(recordSourceId, "source cannot be null");
      Preconditions.checkArgument(raw != null && rawMime != null || raw == null && rawMime == null, "raw and rawMime have both to be null or not null");
      this.header = new HeaderImpl();
      if (raw != null) {
         this.header.setRaw(raw);
         this.header.setRawMimeType(rawMime);
      }

      this.header.setStageCreator(stageCreator);
      this.header.setSourceId(recordSourceId);
   }

   public RecordImpl(String stageCreator, Record originatorRecord, byte[] raw, String rawMime) {
      this(stageCreator, originatorRecord.getHeader().getSourceId(), raw, rawMime);
      String trackingId = originatorRecord.getHeader().getTrackingId();
      if (trackingId != null) {
         this.header.setTrackingId(trackingId);
      }

   }

   protected RecordImpl(RecordImpl record) {
      this.isInitialRecord = true;
      Preconditions.checkNotNull(record, "record cannot be null");
      this.header = record.header.clone();
      this.value = record.value != null ? record.value.clone() : null;
      this.isInitialRecord = record.isInitialRecord();
   }

   public void addStageToStagePath(String stage) {
      Preconditions.checkNotNull(stage, "stage cannot be null");
      String currentPath = this.header.getStagesPath() == null ? "" : this.header.getStagesPath() + ":";
      this.header.setStagesPath(currentPath + stage);
   }

   public void createTrackingId() {
      String currentTrackingId = this.header.getTrackingId();
      String newTrackingId = this.getHeader().getSourceId() + "::" + this.getHeader().getStagesPath();
      if (currentTrackingId != null) {
         this.header.setPreviousTrackingId(currentTrackingId);
      }

      this.header.setTrackingId(newTrackingId);
   }

   public boolean isInitialRecord() {
      return this.isInitialRecord;
   }

   public void setInitialRecord(boolean isInitialRecord) {
      this.isInitialRecord = isInitialRecord;
   }

   public HeaderImpl getHeader() {
      return this.header;
   }

   public Field get() {
      return this.value;
   }

   public Field set(Field field) {
      Field oldData = this.value;
      this.value = field;
      return oldData;
   }

   protected FieldWithPath createFieldWithPath(String singleQuoteEscapedPath, String doubleQuoteEscapedPath, Field field) {
      FieldWithPath fieldWithPath = null;
      if (field != null) {
         if (field.getValue() == null) {
            fieldWithPath = new FieldWithPath(singleQuoteEscapedPath, doubleQuoteEscapedPath, field.getType(), null, field.getAttributes());
         } else {
            switch (field.getType()) {
               case LIST_MAP:
               case MAP:
                  Map map = new LinkedHashMap();
                  Iterator var14 = ((Map)field.getValue()).entrySet().iterator();

                  while(var14.hasNext()) {
                     Map.Entry entry = (Map.Entry)var14.next();
                     String ePath1;
                     String ePath2;
                     if (this.header.getAttribute("transformerRecord") != null) {
                        if (StringUtils.isEmpty(singleQuoteEscapedPath)) {
                           ePath1 = EscapeUtil.singleQuoteEscape((String)entry.getKey());
                           ePath2 = EscapeUtil.doubleQuoteEscape((String)entry.getKey());
                        } else {
                           ePath1 = singleQuoteEscapedPath + "." + EscapeUtil.singleQuoteEscape((String)entry.getKey());
                           ePath2 = doubleQuoteEscapedPath + "." + EscapeUtil.doubleQuoteEscape((String)entry.getKey());
                        }
                     } else {
                        ePath1 = singleQuoteEscapedPath + "/" + EscapeUtil.singleQuoteEscape((String)entry.getKey());
                        ePath2 = doubleQuoteEscapedPath + "/" + EscapeUtil.doubleQuoteEscape((String)entry.getKey());
                     }

                     Field eField = (Field)entry.getValue();
                     map.put((String)entry.getKey(), this.createFieldWithPath(ePath1, ePath2, eField));
                  }

                  fieldWithPath = new FieldWithPath(singleQuoteEscapedPath, doubleQuoteEscapedPath, field.getType(), map, field.getAttributes());
                  break;
               case LIST:
                  List list = new ArrayList();
                  List fList = (List)field.getValue();

                  for(int i = 0; i < fList.size(); ++i) {
                     String ePath1 = singleQuoteEscapedPath + "[" + i + "]";
                     String ePath2 = doubleQuoteEscapedPath + "[" + i + "]";
                     list.add(this.createFieldWithPath(ePath1, ePath2, (Field)fList.get(i)));
                  }

                  fieldWithPath = new FieldWithPath(singleQuoteEscapedPath, doubleQuoteEscapedPath, Type.LIST, list, field.getAttributes());
                  break;
               default:
                  fieldWithPath = new FieldWithPath(singleQuoteEscapedPath, doubleQuoteEscapedPath, field.getType(), field.getValue(), field.getAttributes());
            }
         }
      }

      return fieldWithPath;
   }

   public FieldWithPath getValue() {
      return this.createFieldWithPath("", "", this.get());
   }

   List parse(String fieldPath) {
      return CachedPathElement.parse(fieldPath);
   }

   private List get(List elements) {
      List fields = new ArrayList(elements.size());
      if (this.value != null) {
         Field current = this.value;

         for(int i = 0; current != null && i < elements.size(); ++i) {
            Field next = null;
            PathElement element = (PathElement)elements.get(i);
            Field field;
            switch (element.getType()) {
               case ROOT:
                  fields.add(current);
                  next = current;
                  break;
               case MAP:
                  if (current.getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST_MAP})) {
                     String name = element.getName();
                     Map map = current.getValueAsMap();
                     if (map != null) {
                        field = (Field)map.get(name);
                        if (field != null) {
                           fields.add(field);
                           next = field;
                        }
                     }
                  }
                  break;
               case LIST:
                  if (current.getType().isOneOf(new Field.Type[]{Type.LIST, Type.LIST_MAP})) {
                     int index = element.getIndex();
                     List list = current.getValueAsList();
                     if (list != null && list.size() > index) {
                        field = (Field)list.get(index);
                        fields.add(field);
                        next = field;
                     }
                  }
               case FIELD_EXPRESSION:
            }

            current = next;
         }
      }

      return fields;
   }

   public Field get(String fieldPath) {
      if (!"/".equals(fieldPath) && !fieldPath.isEmpty()) {
         List elements = this.parse(fieldPath);
         List fields = this.get(elements);
         return elements.size() == fields.size() ? (Field)fields.get(fields.size() - 1) : null;
      } else {
         return this.value;
      }
   }

   public Field delete(String fieldPath) {
      List elements = this.parse(fieldPath);
      List fields = this.get(elements);
      Field deleted = null;
      int fieldPos = fields.size();
      if (elements.size() == fieldPos) {
         --fieldPos;
         if (fieldPos == 0) {
            deleted = this.value;
            this.value = null;
         } else {
            PathElement element = (PathElement)elements.get(fieldPos);
            switch (element.getType()) {
               case MAP:
                  deleted = (Field)((Field)fields.get(fieldPos - 1)).getValueAsMap().remove(element.getName());
                  break;
               case LIST:
                  deleted = (Field)((Field)fields.get(fieldPos - 1)).getValueAsList().remove(element.getIndex());
                  break;
               case FIELD_EXPRESSION:
               default:
                  throw new IllegalStateException("Unexpected field type " + element.getType());
            }
         }
      }

      return deleted;
   }

   public boolean has(String fieldPath) {
      List elements = this.parse(fieldPath);
      List fields = this.get(elements);
      return elements.size() == fields.size();
   }

   /** @deprecated */
   @Deprecated
   public Set getFieldPaths() {
      return this.gatherPaths(false);
   }

   public Set getEscapedFieldPaths() {
      return this.gatherPaths(true);
   }

   public List getEscapedFieldPathsOrdered() {
      return new ArrayList(this.gatherPathsOrdered(true));
   }

   private LinkedHashSet gatherPathsOrdered(boolean includeSingleQuotes) {
      LinkedHashSet paths = new LinkedHashSet();
      if (this.value != null) {
         paths.add("");
         switch (this.value.getType()) {
            case LIST_MAP:
               this.gatherPaths("", (Map)this.value.getValueAsListMap(), paths, includeSingleQuotes);
               break;
            case LIST:
               this.gatherPaths("", this.value.getValueAsList(), paths, includeSingleQuotes);
               break;
            case MAP:
               this.gatherPaths("", this.value.getValueAsMap(), paths, includeSingleQuotes);
         }
      }

      return paths;
   }

   private Set gatherPaths(boolean includeSingleQuotes) {
      return this.gatherPathsOrdered(includeSingleQuotes);
   }

   private void gatherPaths(String base, Map map, LinkedHashSet paths, boolean includeSingleQuotes) {
      base = base + "/";
      if (map != null) {
         Iterator var5 = map.entrySet().iterator();

         while(var5.hasNext()) {
            Map.Entry entry = (Map.Entry)var5.next();
            paths.add(base + escapeName((String)entry.getKey(), includeSingleQuotes));
            switch (((Field)entry.getValue()).getType()) {
               case LIST_MAP:
                  this.gatherPaths(base + escapeName((String)entry.getKey(), includeSingleQuotes), (Map)((Field)entry.getValue()).getValueAsListMap(), paths, includeSingleQuotes);
                  break;
               case LIST:
                  this.gatherPaths(base + escapeName((String)entry.getKey(), includeSingleQuotes), ((Field)entry.getValue()).getValueAsList(), paths, includeSingleQuotes);
                  break;
               case MAP:
                  this.gatherPaths(base + escapeName((String)entry.getKey(), includeSingleQuotes), ((Field)entry.getValue()).getValueAsMap(), paths, includeSingleQuotes);
            }
         }
      }

   }

   private void gatherPaths(String base, List list, LinkedHashSet paths, boolean includeSingleQuotes) {
      if (list != null) {
         for(int i = 0; i < list.size(); ++i) {
            paths.add(base + "[" + i + "]");
            Field element = (Field)list.get(i);
            switch (element.getType()) {
               case LIST_MAP:
                  this.gatherPaths(base + "[" + i + "]", (Map)element.getValueAsListMap(), paths, includeSingleQuotes);
                  break;
               case LIST:
                  this.gatherPaths(base + "[" + i + "]", element.getValueAsList(), paths, includeSingleQuotes);
                  break;
               case MAP:
                  this.gatherPaths(base + "[" + i + "]", element.getValueAsMap(), paths, includeSingleQuotes);
            }
         }
      }

   }

   public static String escapeName(String name, boolean includeSingleQuotes) {
      if (includeSingleQuotes) {
         return EscapeUtil.singleQuoteEscape(name);
      } else {
         StringBuilder sb = new StringBuilder(name.length() * 2);
         char[] chars = name.toCharArray();
         char[] var4 = chars;
         int var5 = chars.length;

         for(int var6 = 0; var6 < var5; ++var6) {
            char c = var4[var6];
            if (c == '/') {
               sb.append("//");
            } else if (c == '[') {
               sb.append("[[");
            } else if (c == ']') {
               sb.append("]]");
            } else {
               sb.append(c);
            }
         }

         return sb.toString();
      }
   }

   public String toString() {
      return Utils.format("Record[headers='{}' data='{}']", new Object[]{this.header, this.value});
   }

   public int hashCode() {
      return this.getEscapedFieldPaths().hashCode();
   }

   public boolean equals(Object obj) {
      boolean eq = this == obj;
      if (!eq && obj != null && obj instanceof RecordImpl) {
         RecordImpl other = (RecordImpl)obj;
         eq = this.header.equals(other.header);
         eq = eq && (this.value != null && other.value != null || this.value == null && other.value == null);
         if (eq && this.value != null) {
            eq = this.value.equals(other.value);
         }
      }

      return eq;
   }

   public RecordImpl clone() {
      return new RecordImpl(this);
   }

   public Field set(String fieldPath, Field newField, boolean createFieldPath) {
      Field fieldToReplace;
      if (!"/".equals(fieldPath) && !fieldPath.isEmpty()) {
         List elements = this.parse(fieldPath);
         List fields = this.get(elements);
         int fieldPos = fields.size();
         if (elements.size() == fieldPos) {
            --fieldPos;
            fieldToReplace = this.doSet(fieldPos, newField, elements, fields);
         } else if (elements.size() - 1 == fieldPos) {
            fieldToReplace = this.doSet(fieldPos, newField, elements, fields);
         } else {
            if (!createFieldPath) {
               throw new IllegalArgumentException(Utils.format("Field-path '{}' not reachable", new Object[]{fieldPath}));
            }

            for(int i = fieldPos; i < elements.size() - 1; ++i) {
               Field mapField = Field.create(new HashMap());
               this.doSet(fields.size(), mapField, elements, fields);
               fields.add(mapField);
            }

            fieldToReplace = this.doSet(fields.size(), newField, elements, fields);
         }
      } else {
         fieldToReplace = this.value;
         this.value = newField;
      }

      return fieldToReplace;
   }

   private Field doSet(int fieldPos, Field newField, List elements, List fields) {
      Field fieldToReplace = null;
      if (fieldPos == 0) {
         fieldToReplace = this.value;
         this.value = newField;
      } else {
         switch (((PathElement)elements.get(fieldPos)).getType()) {
            case ROOT:
            case FIELD_EXPRESSION:
            default:
               break;
            case MAP:
               String elementName = ((PathElement)elements.get(fieldPos)).getName();
               fieldToReplace = (Field)((Field)fields.get(fieldPos - 1)).getValueAsMap().put(elementName, newField);
               break;
            case LIST:
               int elementIndex = ((PathElement)elements.get(fieldPos)).getIndex();
               Field parentField = (Field)fields.get(fieldPos - 1);
               if (elementIndex == parentField.getValueAsList().size()) {
                  parentField.getValueAsList().add(newField);
               } else {
                  fieldToReplace = (Field)parentField.getValueAsList().set(elementIndex, newField);
               }
         }
      }

      return fieldToReplace;
   }

   public void forEachField(FieldVisitor visitor) throws StageException {
      RecordFieldImpl recordField = new RecordFieldImpl(this);
      if (this.value != null) {
         this.visitFieldsInternal(recordField, visitor, "", "", this.value, null);
      }

   }

   private void visitFieldsInternal(RecordFieldImpl recordField, FieldVisitor visitor, String name, String path, Field currentField, Field parentField) throws StageException {
      label24:
      switch (currentField.getType()) {
         case LIST_MAP:
         case MAP:
            Iterator var10 = currentField.getValueAsMap().entrySet().iterator();

            while(true) {
               if (!var10.hasNext()) {
                  break label24;
               }

               Map.Entry entry = (Map.Entry)var10.next();
               this.visitFieldsInternal(recordField, visitor, (String)entry.getKey(), path + "/" + escapeName((String)entry.getKey(), true), (Field)entry.getValue(), currentField);
            }
         case LIST:
            int index = 0;

            for(Iterator var8 = currentField.getValueAsList().iterator(); var8.hasNext(); ++index) {
               Field childField = (Field)var8.next();
               this.visitFieldsInternal(recordField, visitor, name, path + "[" + index + "]", childField, currentField);
            }
      }

      recordField.path = path;
      recordField.name = name;
      recordField.field = currentField;
      recordField.parentField = parentField;
      visitor.visit(recordField);
   }

   protected static class FieldWithPath {
      private final String sqPath;
      private final String dqPath;
      private final Field.Type type;
      private final Object value;
      private final Map attributes;

      public FieldWithPath(String singleQuoteEscapedPath, String doubleQuoteEscapedPath, Field.Type type, Object value) {
         this(singleQuoteEscapedPath, doubleQuoteEscapedPath, type, value, null);
      }

      public FieldWithPath(String singleQuoteEscapedPath, String doubleQuoteEscapedPath, Field.Type type, Object value, Map attributes) {
         this.sqPath = singleQuoteEscapedPath;
         this.dqPath = doubleQuoteEscapedPath;
         this.type = type;
         this.value = value;
         if (attributes == null) {
            this.attributes = null;
         } else {
            this.attributes = new LinkedHashMap(attributes);
         }

      }

      public String getSQPath() {
         return this.sqPath;
      }

      public String getDQPath() {
         return this.dqPath;
      }

      public String getType() {
         return this.type.toString();
      }

      @JsonSerialize(
         include = Inclusion.NON_NULL
      )
      public Map getAttributes() {
         return this.attributes == null ? null : Collections.unmodifiableMap(this.attributes);
      }

      public Object getValue() {
         Object v = this.value;
         if (this.value != null) {
            switch (this.type) {
               case INTEGER:
               case LONG:
               case FLOAT:
               case DOUBLE:
                  v = this.value.toString();
                  break;
               case LIST_MAP:
                  return new ArrayList(((Map)this.value).values());
            }
         }

         return v;
      }

      public String toString() {
         return Utils.format("FieldWithPath[path='{}', type='{}', value='{}']", new Object[]{this.getSQPath(), this.getType(), this.getValue()});
      }
   }

   private static class RecordFieldImpl implements RecordField {
      String name;
      String path;
      Field field;
      Field parentField;
      Record record;

      RecordFieldImpl(Record record) {
         this.record = record;
      }

      public String getFieldPath() {
         return this.path;
      }

      public String getFieldName() {
         return this.name;
      }

      public Field getParentField() {
         return this.parentField;
      }

      public Field getField() {
         return this.field;
      }

      public Record getRecord() {
         return this.record;
      }
   }
}
