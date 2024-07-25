package com.streamsets.pipeline.lib.util;

import com.google.protobuf.ByteString;
import com.google.protobuf.DescriptorProtos;
import com.google.protobuf.Descriptors;
import com.google.protobuf.DynamicMessage;
import com.google.protobuf.UnknownFieldSet;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.protobuf.Errors;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import org.apache.commons.codec.binary.Base64;

public class ProtobufTypeUtil {
   private static final String FORWARD_SLASH = "/";
   private static final String KEY = "key";
   private static final String VALUE = "value";
   static final String PROTOBUF_UNKNOWN_FIELDS_PREFIX = "protobuf.unknown.fields.";

   private ProtobufTypeUtil() {
   }

   public static Descriptors.Descriptor getDescriptor(ProtoConfigurableEntity.Context context, String protoDescriptorFile, String messageType, Map messageTypeToExtensionMap, Map defaultValueMap) throws StageException {
      File descriptorFileHandle = new File(context.getResourcesDirectory(), protoDescriptorFile);

      try {
         FileInputStream fin = new FileInputStream(descriptorFileHandle);

         Descriptors.Descriptor var11;
         try {
            DescriptorProtos.FileDescriptorSet set = DescriptorProtos.FileDescriptorSet.parseFrom((InputStream)fin);
            Map fileDescriptorDependentsMap = new HashMap();
            Map fileDescriptorMap = new HashMap();
            getAllFileDescriptors(set, fileDescriptorDependentsMap, fileDescriptorMap);
            Descriptors.Descriptor descriptor = getDescriptor(set, fileDescriptorMap, protoDescriptorFile, messageType);
            populateDefaultsAndExtensions(fileDescriptorMap, messageTypeToExtensionMap, defaultValueMap);
            var11 = descriptor;
         } catch (Throwable var13) {
            try {
               fin.close();
            } catch (Throwable var12) {
               var13.addSuppressed(var12);
            }

            throw var13;
         }

         fin.close();
         return var11;
      } catch (FileNotFoundException var14) {
         throw new StageException(Errors.PROTOBUF_06, new Object[]{descriptorFileHandle.getAbsolutePath(), var14});
      } catch (IOException var15) {
         throw new StageException(Errors.PROTOBUF_08, new Object[]{var15.toString(), var15});
      }
   }

   public static void getAllFileDescriptors(DescriptorProtos.FileDescriptorSet set, Map dependenciesMap, Map fileDescriptorMap) throws StageException {
      List fileList = set.getFileList();

      try {
         Iterator var4 = fileList.iterator();

         while(var4.hasNext()) {
            DescriptorProtos.FileDescriptorProto fdp = (DescriptorProtos.FileDescriptorProto)var4.next();
            if (!fileDescriptorMap.containsKey(fdp.getName())) {
               Set dependencies = (Set)dependenciesMap.get(fdp.getName());
               if (dependencies == null) {
                  dependencies = new LinkedHashSet();
                  dependenciesMap.put(fdp.getName(), dependencies);
                  ((Set)dependencies).addAll(getDependencies(dependenciesMap, fileDescriptorMap, fdp, set));
               }

               Descriptors.FileDescriptor fileDescriptor = Descriptors.FileDescriptor.buildFrom(fdp, (Descriptors.FileDescriptor[])((Set)dependencies).toArray(new Descriptors.FileDescriptor[((Set)dependencies).size()]));
               fileDescriptorMap.put(fdp.getName(), fileDescriptor);
            }
         }

      } catch (Descriptors.DescriptorValidationException var8) {
         throw new StageException(Errors.PROTOBUF_07, new Object[]{var8.getDescription(), var8});
      }
   }

   public static void populateDefaultsAndExtensions(Map fileDescriptorMap, Map typeToExtensionMap, Map defaultValueMap) {
      Iterator var3 = fileDescriptorMap.values().iterator();

      while(var3.hasNext()) {
         Descriptors.FileDescriptor f = (Descriptors.FileDescriptor)var3.next();
         Iterator var5 = f.getExtensions().iterator();

         while(var5.hasNext()) {
            Descriptors.FieldDescriptor fieldDescriptor = (Descriptors.FieldDescriptor)var5.next();
            String containingType = fieldDescriptor.getContainingType().getFullName();
            Set fieldDescriptors = (Set)typeToExtensionMap.get(containingType);
            if (fieldDescriptors == null) {
               fieldDescriptors = new LinkedHashSet();
               typeToExtensionMap.put(containingType, fieldDescriptors);
            }

            ((Set)fieldDescriptors).add(fieldDescriptor);
            if (fieldDescriptor.hasDefaultValue()) {
               defaultValueMap.put(containingType + "." + fieldDescriptor.getName(), fieldDescriptor.getDefaultValue());
            }
         }

         var5 = f.getMessageTypes().iterator();

         while(var5.hasNext()) {
            Descriptors.Descriptor d = (Descriptors.Descriptor)var5.next();
            addDefaultsAndExtensions(typeToExtensionMap, defaultValueMap, d);
         }
      }

   }

   public static Descriptors.Descriptor getDescriptor(DescriptorProtos.FileDescriptorSet set, Map fileDescriptorMap, String descriptorFile, String qualifiedMessageType) throws StageException {
      String packageName = null;
      String messageType = qualifiedMessageType;
      int lastIndex = qualifiedMessageType.lastIndexOf(46);
      if (lastIndex != -1) {
         packageName = qualifiedMessageType.substring(0, lastIndex);
         messageType = qualifiedMessageType.substring(lastIndex + 1);
      }

      DescriptorProtos.FileDescriptorProto file = getFileDescProtoForMsgType(packageName, messageType, set);
      if (file == null) {
         throw new StageException(Errors.PROTOBUF_00, new Object[]{qualifiedMessageType, descriptorFile});
      } else {
         Descriptors.FileDescriptor fileDescriptor = (Descriptors.FileDescriptor)fileDescriptorMap.get(file.getName());
         return fileDescriptor.findMessageTypeByName(messageType);
      }
   }

   private static DescriptorProtos.FileDescriptorProto getFileDescProtoForMsgType(String packageName, String messageType, DescriptorProtos.FileDescriptorSet set) {
      DescriptorProtos.FileDescriptorProto file = null;
      Iterator var4 = set.getFileList().iterator();

      while(var4.hasNext()) {
         DescriptorProtos.FileDescriptorProto fileDescriptorProto = (DescriptorProtos.FileDescriptorProto)var4.next();
         if (packageMatch(fileDescriptorProto, packageName)) {
            file = containsMessageType(fileDescriptorProto, messageType);
            if (file != null) {
               break;
            }
         }
      }

      return file;
   }

   private static DescriptorProtos.FileDescriptorProto containsMessageType(DescriptorProtos.FileDescriptorProto fileDescriptorProto, String messageType) {
      DescriptorProtos.FileDescriptorProto file = null;
      Iterator var3 = getAllMessageTypesInDescriptorProto(fileDescriptorProto).iterator();

      while(var3.hasNext()) {
         DescriptorProtos.DescriptorProto descriptorProto = (DescriptorProtos.DescriptorProto)var3.next();
         if (messageType.equals(descriptorProto.getName())) {
            file = fileDescriptorProto;
            break;
         }
      }

      return file;
   }

   private static boolean packageMatch(DescriptorProtos.FileDescriptorProto fileDescriptorProto, String packageName) {
      boolean packageMatch = false;
      if (packageName != null && packageName.equals(fileDescriptorProto.getPackage())) {
         packageMatch = true;
      } else if (packageName == null && !fileDescriptorProto.hasPackage()) {
         packageMatch = true;
      }

      return packageMatch;
   }

   public static Field protobufToSdcField(Record record, String fieldPath, Descriptors.Descriptor descriptor, Map messageTypeToExtensionMap, Object message) throws DataParserException {
      LinkedHashMap sdcRecordMapFieldValue = new LinkedHashMap();
      Map protobufFields = new LinkedHashMap();
      Iterator var7 = descriptor.getFields().iterator();

      while(var7.hasNext()) {
         Descriptors.FieldDescriptor fieldDescriptor = (Descriptors.FieldDescriptor)var7.next();
         protobufFields.put(fieldDescriptor.getName(), fieldDescriptor);
      }

      Map values = ((DynamicMessage)message).getAllFields();
      Iterator var14 = protobufFields.values().iterator();

      Descriptors.FieldDescriptor fieldDescriptor;
      Object value;
      while(var14.hasNext()) {
         fieldDescriptor = (Descriptors.FieldDescriptor)var14.next();
         value = values.get(fieldDescriptor);
         sdcRecordMapFieldValue.put(fieldDescriptor.getName(), createField(record, fieldPath, fieldDescriptor, messageTypeToExtensionMap, value));
      }

      if (messageTypeToExtensionMap.containsKey(descriptor.getFullName())) {
         var14 = ((Set)messageTypeToExtensionMap.get(descriptor.getFullName())).iterator();

         while(var14.hasNext()) {
            fieldDescriptor = (Descriptors.FieldDescriptor)var14.next();
            if (values.containsKey(fieldDescriptor)) {
               value = values.get(fieldDescriptor);
               sdcRecordMapFieldValue.put(fieldDescriptor.getName(), createField(record, fieldPath, fieldDescriptor, messageTypeToExtensionMap, value));
            }
         }
      }

      UnknownFieldSet unknownFields = ((DynamicMessage)message).getUnknownFields();
      if (!unknownFields.asMap().isEmpty()) {
         ByteArrayOutputStream bOut = new ByteArrayOutputStream();

         try {
            unknownFields.writeDelimitedTo(bOut);
            bOut.flush();
            bOut.close();
         } catch (IOException var12) {
            throw new DataParserException(Errors.PROTOBUF_10, new Object[]{var12.toString(), var12});
         }

         String path = fieldPath.isEmpty() ? "/" : fieldPath;
         byte[] bytes = Base64.encodeBase64(bOut.toByteArray());
         record.getHeader().setAttribute("protobuf.unknown.fields." + path, new String(bytes, StandardCharsets.UTF_8));
      }

      return Field.createListMap(sdcRecordMapFieldValue);
   }

   private static Field createField(Record record, String fieldPath, Descriptors.FieldDescriptor fieldDescriptor, Map messageTypeToExtensionMap, Object message) throws DataParserException {
      Field newField;
      if (message == null) {
         Object defaultValue = null;
         Descriptors.FieldDescriptor.JavaType javaType = fieldDescriptor.getJavaType();
         if (fieldDescriptor.isOptional() && fieldDescriptor.getJavaType() != Descriptors.FieldDescriptor.JavaType.MESSAGE) {
            defaultValue = fieldDescriptor.getDefaultValue();
            if (javaType == Descriptors.FieldDescriptor.JavaType.BYTE_STRING && defaultValue instanceof ByteString) {
               defaultValue = ((ByteString)defaultValue).toByteArray();
            }
         }

         newField = Field.create(getFieldType(javaType), defaultValue);
      } else if (fieldDescriptor.isMapField()) {
         Map sdcMapFieldValues = new HashMap();
         Collection mapEntries = (Collection)message;
         Iterator var8 = mapEntries.iterator();

         while(var8.hasNext()) {
            DynamicMessage dynamicMessage = (DynamicMessage)var8.next();
            Map kv = dynamicMessage.getAllFields();
            String key = null;
            Object value = null;
            Descriptors.FieldDescriptor valueDescriptor = null;
            Iterator var14 = kv.entrySet().iterator();

            while(var14.hasNext()) {
               Map.Entry entry = (Map.Entry)var14.next();
               switch (((Descriptors.FieldDescriptor)entry.getKey()).getName()) {
                  case "key":
                     key = entry.getValue().toString();
                     break;
                  case "value":
                     value = entry.getValue();
                     valueDescriptor = (Descriptors.FieldDescriptor)entry.getKey();
                     break;
                  default:
                     throw new DataParserException(Errors.PROTOBUF_09, new Object[]{((Descriptors.FieldDescriptor)entry.getKey()).getName()});
               }
            }

            if (key != null && valueDescriptor != null) {
               sdcMapFieldValues.put(key, createSdcField(record, fieldPath, valueDescriptor, messageTypeToExtensionMap, value));
            }
         }

         newField = Field.create(sdcMapFieldValues);
      } else if (fieldDescriptor.isRepeated()) {
         List list = (List)message;
         List listField = new ArrayList();

         for(int i = 0; i < list.size(); ++i) {
            if (fieldDescriptor.getJavaType() == Descriptors.FieldDescriptor.JavaType.MESSAGE) {
               listField.add(protobufToSdcField(record, fieldPath + "[" + i + "]", fieldDescriptor.getMessageType(), messageTypeToExtensionMap, list.get(i)));
            } else {
               listField.add(createSdcField(record, fieldPath + "[" + i + "]", fieldDescriptor, messageTypeToExtensionMap, list.get(i)));
            }
         }

         newField = Field.create(listField);
      } else {
         newField = createSdcField(record, fieldPath, fieldDescriptor, messageTypeToExtensionMap, message);
      }

      return newField;
   }

   private static Field createSdcField(Record record, String fieldPath, Descriptors.FieldDescriptor fieldDescriptor, Map messageTypeToExtensionMap, Object value) throws DataParserException {
      Field f;
      switch (fieldDescriptor.getJavaType()) {
         case BOOLEAN:
            f = Field.create(Type.BOOLEAN, value);
            break;
         case BYTE_STRING:
            f = Field.create(Type.BYTE_ARRAY, ((ByteString)value).toByteArray());
            break;
         case DOUBLE:
            f = Field.create(Type.DOUBLE, value);
            break;
         case ENUM:
            f = Field.create(Type.STRING, ((Descriptors.EnumValueDescriptor)value).getName());
            break;
         case FLOAT:
            f = Field.create(Type.FLOAT, value);
            break;
         case INT:
            f = Field.create(Type.INTEGER, value);
            break;
         case LONG:
            f = Field.create(Type.LONG, value);
            break;
         case STRING:
            f = Field.create(Type.STRING, value);
            break;
         case MESSAGE:
            f = protobufToSdcField(record, fieldPath + "/" + fieldDescriptor.getName(), fieldDescriptor.getMessageType(), messageTypeToExtensionMap, value);
            break;
         default:
            throw new DataParserException(Errors.PROTOBUF_03, new Object[]{fieldDescriptor.getJavaType().name()});
      }

      return f;
   }

   private static Field.Type getFieldType(Descriptors.FieldDescriptor.JavaType javaType) throws DataParserException {
      Field.Type type;
      switch (javaType) {
         case BOOLEAN:
            type = Type.BOOLEAN;
            break;
         case BYTE_STRING:
            type = Type.BYTE_ARRAY;
            break;
         case DOUBLE:
            type = Type.DOUBLE;
            break;
         case ENUM:
            type = Type.STRING;
            break;
         case FLOAT:
            type = Type.FLOAT;
            break;
         case INT:
            type = Type.INTEGER;
            break;
         case LONG:
            type = Type.LONG;
            break;
         case STRING:
            type = Type.STRING;
            break;
         case MESSAGE:
            type = Type.MAP;
            break;
         default:
            throw new DataParserException(Errors.PROTOBUF_03, new Object[]{javaType});
      }

      return type;
   }

   private static List getAllMessageTypesInDescriptorProto(DescriptorProtos.FileDescriptorProto fileDescriptorProto) {
      Queue queue = new LinkedList();
      queue.addAll(fileDescriptorProto.getMessageTypeList());
      List result = new ArrayList();

      while(!queue.isEmpty()) {
         DescriptorProtos.DescriptorProto descriptorProto = (DescriptorProtos.DescriptorProto)queue.poll();
         queue.addAll(descriptorProto.getNestedTypeList());
         result.add(descriptorProto);
      }

      return result;
   }

   private static Set getDependencies(Map dependenciesMap, Map fileDescriptorMap, DescriptorProtos.FileDescriptorProto file, DescriptorProtos.FileDescriptorSet set) throws StageException {
      Set result = new LinkedHashSet();

      Descriptors.FileDescriptor fileDescriptor;
      for(Iterator var5 = file.getDependencyList().iterator(); var5.hasNext(); result.add(fileDescriptor)) {
         String name = (String)var5.next();
         DescriptorProtos.FileDescriptorProto fileDescriptorProto = null;
         Iterator var8 = set.getFileList().iterator();

         while(var8.hasNext()) {
            DescriptorProtos.FileDescriptorProto fdp = (DescriptorProtos.FileDescriptorProto)var8.next();
            if (name.equals(fdp.getName())) {
               fileDescriptorProto = fdp;
               break;
            }
         }

         if (fileDescriptorProto == null) {
            throw new StageException(Errors.PROTOBUF_01, new Object[]{file.getName()});
         }

         if (fileDescriptorMap.containsKey(fileDescriptorProto.getName())) {
            fileDescriptor = (Descriptors.FileDescriptor)fileDescriptorMap.get(fileDescriptorProto.getName());
         } else {
            Set deps = new LinkedHashSet();
            if (dependenciesMap.containsKey(name)) {
               deps.addAll((Collection)dependenciesMap.get(name));
            } else {
               deps.addAll(getDependencies(dependenciesMap, fileDescriptorMap, fileDescriptorProto, set));
            }

            try {
               fileDescriptor = Descriptors.FileDescriptor.buildFrom(fileDescriptorProto, (Descriptors.FileDescriptor[])deps.toArray(new Descriptors.FileDescriptor[deps.size()]));
            } catch (Descriptors.DescriptorValidationException var11) {
               throw new StageException(Errors.PROTOBUF_07, new Object[]{var11.getDescription(), var11});
            }
         }
      }

      return result;
   }

   private static void addDefaultsAndExtensions(Map e, Map defaultValueMap, Descriptors.Descriptor d) {
      Iterator var3 = d.getExtensions().iterator();

      Descriptors.FieldDescriptor fieldDescriptor;
      while(var3.hasNext()) {
         fieldDescriptor = (Descriptors.FieldDescriptor)var3.next();
         String containingType = fieldDescriptor.getContainingType().getFullName();
         Set fieldDescriptors = (Set)e.get(containingType);
         if (fieldDescriptors == null) {
            fieldDescriptors = new LinkedHashSet();
            e.put(containingType, fieldDescriptors);
         }

         ((Set)fieldDescriptors).add(fieldDescriptor);
         if (fieldDescriptor.hasDefaultValue()) {
            defaultValueMap.put(fieldDescriptor.getContainingType().getFullName() + "." + fieldDescriptor.getName(), fieldDescriptor.getDefaultValue());
         }
      }

      var3 = d.getFields().iterator();

      while(var3.hasNext()) {
         fieldDescriptor = (Descriptors.FieldDescriptor)var3.next();
         if (fieldDescriptor.hasDefaultValue()) {
            defaultValueMap.put(d.getFullName() + "." + fieldDescriptor.getName(), fieldDescriptor.getDefaultValue());
         }
      }

      var3 = d.getNestedTypes().iterator();

      while(var3.hasNext()) {
         Descriptors.Descriptor nestedType = (Descriptors.Descriptor)var3.next();
         addDefaultsAndExtensions(e, defaultValueMap, nestedType);
      }

   }

   public static DynamicMessage sdcFieldToProtobufMsg(Record record, Descriptors.Descriptor desc, Map messageTypeToExtensionMap, Map defaultValueMap) throws DataGeneratorException {
      return sdcFieldToProtobufMsg(record, record.get(), "", desc, messageTypeToExtensionMap, defaultValueMap);
   }

   private static DynamicMessage sdcFieldToProtobufMsg(Record record, Field field, String fieldPath, Descriptors.Descriptor desc, Map messageTypeToExtensionMap, Map defaultValueMap) throws DataGeneratorException {
      if (field == null) {
         return null;
      } else {
         DynamicMessage.Builder builder = DynamicMessage.newBuilder(desc);
         List fields = new ArrayList();
         fields.addAll(desc.getFields());
         if (messageTypeToExtensionMap.containsKey(desc.getFullName())) {
            fields.addAll((Collection)messageTypeToExtensionMap.get(desc.getFullName()));
         }

         Map valueAsMap = field.getValueAsMap();
         Iterator var9 = fields.iterator();

         while(var9.hasNext()) {
            Descriptors.FieldDescriptor f = (Descriptors.FieldDescriptor)var9.next();
            Field mapField = (Field)valueAsMap.get(f.getName());
            if (f.isMapField()) {
               handleMapField(record, mapField, fieldPath, messageTypeToExtensionMap, defaultValueMap, f, builder);
            } else if (f.isRepeated()) {
               if (mapField != null) {
                  handleRepeatedField(record, mapField, fieldPath, messageTypeToExtensionMap, defaultValueMap, f, builder);
               }
            } else {
               handleNonRepeatedField(record, valueAsMap, fieldPath, messageTypeToExtensionMap, defaultValueMap, desc, f, builder);
            }
         }

         try {
            handleUnknownFields(record, fieldPath, builder);
         } catch (IOException var12) {
            throw new DataGeneratorException(Errors.PROTOBUF_05, new Object[]{var12.toString(), var12});
         }

         return builder.build();
      }
   }

   private static void handleUnknownFields(Record record, String fieldPath, DynamicMessage.Builder builder) throws IOException {
      String path = fieldPath.isEmpty() ? "/" : fieldPath;
      String attribute = record.getHeader().getAttribute("protobuf.unknown.fields." + path);
      if (attribute != null) {
         UnknownFieldSet.Builder unknownFieldBuilder = UnknownFieldSet.newBuilder();
         unknownFieldBuilder.mergeDelimitedFrom(new ByteArrayInputStream(Base64.decodeBase64(attribute.getBytes(StandardCharsets.UTF_8))));
         UnknownFieldSet unknownFieldSet = unknownFieldBuilder.build();
         builder.setUnknownFields(unknownFieldSet);
      }

   }

   private static void handleNonRepeatedField(Record record, Map valueAsMap, String fieldPath, Map messageTypeToExtensionMap, Map defaultValueMap, Descriptors.Descriptor desc, Descriptors.FieldDescriptor f, DynamicMessage.Builder builder) throws DataGeneratorException {
      String keyName = f.getName();
      Object val;
      if (valueAsMap.containsKey(keyName)) {
         val = getValue(f, (Field)valueAsMap.get(keyName), record, fieldPath + "/" + f.getName(), messageTypeToExtensionMap, defaultValueMap);
      } else {
         String key = desc.getFullName() + "." + f.getName();
         if (!defaultValueMap.containsKey(key) && !f.isOptional()) {
            throw new DataGeneratorException(Errors.PROTOBUF_04, new Object[]{record.getHeader().getSourceId(), key});
         }

         val = defaultValueMap.get(key);
      }

      if (val != null) {
         builder.setField(f, val);
      }

   }

   private static void handleMapField(Record record, Field field, String fieldPath, Map messageTypeToExtensionMap, Map defaultValueMap, Descriptors.FieldDescriptor fieldDescriptor, DynamicMessage.Builder builder) throws DataGeneratorException {
      Descriptors.Descriptor mapEntryDescriptor = fieldDescriptor.getMessageType();
      Map sdcMapField = field.getValueAsMap();
      Iterator var9 = sdcMapField.entrySet().iterator();

      while(var9.hasNext()) {
         Map.Entry entry = (Map.Entry)var9.next();
         builder.addRepeatedField(fieldDescriptor, DynamicMessage.newBuilder(mapEntryDescriptor).setField(mapEntryDescriptor.findFieldByName("key"), entry.getKey()).setField(mapEntryDescriptor.findFieldByName("value"), getValue(mapEntryDescriptor.findFieldByName("value"), (Field)entry.getValue(), record, fieldPath + "/" + (String)entry.getKey(), messageTypeToExtensionMap, defaultValueMap)).build());
      }

   }

   private static void handleRepeatedField(Record record, Field field, String fieldPath, Map messageTypeToExtensionMap, Map defaultValueMap, Descriptors.FieldDescriptor f, DynamicMessage.Builder builder) throws DataGeneratorException {
      List toReturn = new ArrayList();
      List valueAsList = field.getValueAsList();
      if (valueAsList != null) {
         for(int i = 0; i < valueAsList.size(); ++i) {
            if (f.getJavaType() == Descriptors.FieldDescriptor.JavaType.MESSAGE) {
               toReturn.add(sdcFieldToProtobufMsg(record, (Field)valueAsList.get(i), fieldPath + "/" + f.getName() + "[" + i + "]", f.getMessageType(), messageTypeToExtensionMap, defaultValueMap));
            } else {
               toReturn.add(getValue(f, (Field)valueAsList.get(i), record, fieldPath + "/" + f.getName(), messageTypeToExtensionMap, defaultValueMap));
            }
         }
      }

      builder.setField(f, toReturn);
   }

   private static Object getValue(Descriptors.FieldDescriptor f, Field field, Record record, String protoFieldPath, Map messageTypeToExtensionMap, Map defaultValueMap) throws DataGeneratorException {
      Object value = null;

      try {
         if (field.getValue() != null) {
            switch (f.getJavaType()) {
               case BOOLEAN:
                  value = field.getValueAsBoolean();
                  break;
               case BYTE_STRING:
                  value = ByteString.copyFrom(field.getValueAsByteArray());
                  break;
               case DOUBLE:
                  value = field.getValueAsDouble();
                  break;
               case ENUM:
                  value = f.getEnumType().findValueByName(field.getValueAsString());
                  break;
               case FLOAT:
                  value = field.getValueAsFloat();
                  break;
               case INT:
                  value = field.getValueAsInteger();
                  break;
               case LONG:
                  value = field.getValueAsLong();
                  break;
               case STRING:
                  value = field.getValueAsString();
                  break;
               case MESSAGE:
                  Descriptors.Descriptor messageType = f.getMessageType();
                  value = sdcFieldToProtobufMsg(record, field, protoFieldPath, messageType, messageTypeToExtensionMap, defaultValueMap);
                  break;
               default:
                  throw new DataGeneratorException(Errors.PROTOBUF_03, new Object[]{f.getJavaType().name()});
            }
         }

         return value;
      } catch (IllegalArgumentException var8) {
         throw new DataGeneratorException(Errors.PROTOBUF_11, new Object[]{field.getValue(), f.getJavaType().name(), var8});
      }
   }
}
