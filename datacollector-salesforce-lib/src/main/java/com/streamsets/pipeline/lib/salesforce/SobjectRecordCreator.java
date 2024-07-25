package com.streamsets.pipeline.lib.salesforce;

import com.google.common.collect.ImmutableMap;
import com.sforce.soap.partner.ChildRelationship;
import com.sforce.soap.partner.DescribeSObjectResult;
import com.sforce.soap.partner.PartnerConnection;
import com.sforce.ws.ConnectionException;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.util.JsonUtil;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import soql.SOQLParser;

public abstract class SobjectRecordCreator extends ForceRecordCreatorImpl {
   private static final Logger LOG = LoggerFactory.getLogger(SobjectRecordCreator.class);
   private static final int MAX_METADATA_TYPES = 100;
   private static final String WILDCARD_SELECT_QUERY = "^SELECT\\s*\\*\\s*FROM\\s*.*";
   private static final Pattern WILDCARD_SELECT_PATTERN = Pattern.compile("^SELECT\\s*\\*\\s*FROM\\s*.*", 32);
   private static final int METADATA_DEPTH = 5;
   private static final List BOOLEAN_TYPES = Arrays.asList("boolean", "checkbox");
   private static final List STRING_TYPES = Arrays.asList("combobox", "email", "encryptedstring", "id", "multipicklist", "phone", "picklist", "reference", "string", "textarea", "url");
   protected static final String UNEXPECTED_TYPE = "Unexpected type: ";
   public static final List DECIMAL_TYPES = Arrays.asList("currency", "double", "percent");
   private static final List INT_TYPES = Collections.singletonList("int");
   private static final List BINARY_TYPES = Collections.singletonList("base64");
   private static final List BYTE_TYPES = Collections.singletonList("byte");
   private static final List DATETIME_TYPES = Arrays.asList("date", "time", "datetime");
   private static final String ANYTYPE = "anyType";
   private static final BigDecimal MAX_OFFSET_INT = new BigDecimal(Integer.MAX_VALUE);
   private static final TimeZone TZ = TimeZone.getTimeZone("GMT");
   private static final String NAME = "Name";
   private static final String COUNT = "count()";
   private static final String ERROR_PARSING_DATA = "Error parsing data";
   private final Map datetimeFormats;
   final String sobjectType;
   protected final ForceInputConfigBean conf;
   Map metadataCache;
   final Stage.Context context;
   private boolean countQuery;

   protected @NotNull Field getField(SoapRecordCreator.XmlType xmlType, Object val, DataType userSpecifiedType) throws StageException {
      if (userSpecifiedType != DataType.USE_SALESFORCE_TYPE) {
         return Field.create(Type.valueOf(userSpecifiedType.getLabel()), val);
      } else {
         Field field;
         if (xmlType == null) {
            field = Field.create(Type.STRING, val == null ? null : val.toString());
         } else {
            switch (xmlType) {
               case DATE_TIME:
                  field = Field.create(xmlType.getFieldType(), val == null ? null : ((GregorianCalendar)val).getTime());
                  break;
               case DATE:
               case INT:
               case DOUBLE:
                  field = Field.create(xmlType.getFieldType(), val);
                  break;
               default:
                  throw new StageException(Errors.FORCE_04, new Object[]{"Unexpected type: " + xmlType});
            }
         }

         return field;
      }
   }

   SobjectRecordCreator(Stage.Context context, ForceInputConfigBean conf, String sobjectType) {
      this.datetimeFormats = ImmutableMap.of("date", SobjectRecordCreator.DateTimeFormat.DATE, "time", SobjectRecordCreator.DateTimeFormat.TIME, "datetime", SobjectRecordCreator.DateTimeFormat.DATE_TIME);
      this.countQuery = false;
      this.context = context;
      this.conf = conf;
      this.sobjectType = sobjectType;
   }

   SobjectRecordCreator(SobjectRecordCreator recordCreator) {
      this(recordCreator.context, recordCreator.conf, recordCreator.sobjectType);
      this.metadataCache = recordCreator.metadataCache;
   }

   public String getSobjectType() {
      return this.sobjectType;
   }

   public boolean metadataCacheExists() {
      return this.metadataCache != null;
   }

   public void clearMetadataCache() {
      this.metadataCache = null;
   }

   public void buildMetadataCacheFromQuery(PartnerConnection partnerConnection, String query) throws StageException {
      LOG.debug("Getting metadata for sobjectType {} - query is {}", this.sobjectType, query);
      List references = new LinkedList();
      this.metadataCache = new LinkedHashMap();

      try {
         this.getAllReferences(partnerConnection, this.metadataCache, Collections.emptyList(), new String[]{this.sobjectType}, 1);
      } catch (ConnectionException var7) {
         throw new StageException(Errors.FORCE_21, new Object[]{this.sobjectType, var7});
      }

      if (query != null) {
         SOQLParser.StatementContext statementContext = ForceUtils.getStatementContext(query);
         this.countQuery = "count()".equalsIgnoreCase(statementContext.fieldList(0).getText());
         Iterator var5 = statementContext.fieldList().iterator();

         while(var5.hasNext()) {
            SOQLParser.FieldListContext flc = (SOQLParser.FieldListContext)var5.next();
            this.getReferencesFromFieldList(partnerConnection, this.metadataCache, this.sobjectType, references, flc);
         }
      }

   }

   public boolean isCountQuery() {
      return this.countQuery;
   }

   private void getReferencesFromFieldList(PartnerConnection partnerConnection, Map metadataMap, String objectType, List references, SOQLParser.FieldListContext flc) throws StageException {
      List objectTypes = new ArrayList();
      objectTypes.add(objectType);
      Iterator var7 = flc.fieldElement().iterator();

      while(true) {
         while(var7.hasNext()) {
            SOQLParser.FieldElementContext fec = (SOQLParser.FieldElementContext)var7.next();
            SOQLParser.SubqueryContext subquery = fec.subquery();
            SOQLParser.TypeOfClauseContext typeofClause = fec.typeOfClause();
            if (subquery != null) {
               this.getReferencesFromFieldList(partnerConnection, metadataMap, ((ObjectMetadata)metadataMap.get(objectType)).getChildSObjectType(subquery.objectList().getText()), references, subquery.fieldList());
            } else if (typeofClause == null) {
               String fieldName = fec.getText();
               String[] pathElements = fieldName.split("\\.");
               this.extractReferences(objectType, references, pathElements);
            } else {
               Iterator var11 = typeofClause.whenThenClause().iterator();

               while(var11.hasNext()) {
                  SOQLParser.WhenThenClauseContext whenThen = (SOQLParser.WhenThenClauseContext)var11.next();
                  String whenObjectType = whenThen.whenObjectType().getText();
                  objectTypes.add(whenObjectType);
                  Iterator var14 = whenThen.whenFieldList().fieldName().iterator();

                  while(var14.hasNext()) {
                     SOQLParser.FieldNameContext fieldName = (SOQLParser.FieldNameContext)var14.next();
                     String[] pathElements = fieldName.getText().split("\\.");
                     this.extractReferences(whenObjectType, references, pathElements);
                  }
               }
            }
         }

         try {
            this.getAllReferences(partnerConnection, metadataMap, references, (String[])objectTypes.toArray(new String[0]), 5);
            return;
         } catch (ConnectionException var17) {
            throw new StageException(Errors.FORCE_21, new Object[]{this.sobjectType, var17});
         }
      }
   }

   public void buildMetadataCacheFromFieldList(PartnerConnection partnerConnection, String fieldList) throws StageException {
      LOG.debug("Getting metadata for sobjectType {} - field list is {}", this.sobjectType, fieldList);
      List references = new LinkedList();
      this.metadataCache = new LinkedHashMap();
      String[] var4 = fieldList.split("\\s*,\\s*");
      int var5 = var4.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         String fieldName = var4[var6];
         String[] pathElements = fieldName.split("\\.");
         this.extractReferences(this.sobjectType, references, pathElements);
      }

      try {
         this.getAllReferences(partnerConnection, this.metadataCache, references, new String[]{this.sobjectType}, 5);
      } catch (ConnectionException var9) {
         throw new StageException(Errors.FORCE_21, new Object[]{this.sobjectType, var9});
      }
   }

   private void extractReferences(String objectType, List references, String[] pathElements) {
      if (pathElements.length > 1) {
         List path = new LinkedList();

         for(int i = 0; i < pathElements.length - 1; ++i) {
            if (i != 0 || !objectType.equalsIgnoreCase(pathElements[i])) {
               path.add(Pair.of(path.isEmpty() ? objectType.toLowerCase() : null, pathElements[i].toLowerCase()));
            }
         }

         references.add(path);
      }

   }

   public void buildMetadataCache(PartnerConnection partnerConnection) throws StageException {
      this.buildMetadataCacheFromQuery(partnerConnection, null);
   }

   private void getAllReferences(PartnerConnection partnerConnection, Map metadataMap, List references, String[] allTypes, int depth) throws ConnectionException {
      if (depth >= 0) {
         List next = new ArrayList();

         label99:
         for(int typeIndex = 0; typeIndex < allTypes.length; typeIndex += 100) {
            int copyTo = Math.min(typeIndex + 100, allTypes.length);
            String[] types = (String[])Arrays.copyOfRange(allTypes, typeIndex, copyTo);
            if (types.length > 1 || !metadataMap.containsKey(types[0])) {
               DescribeSObjectResult[] describeSObjectResults = this.describeSObjects(partnerConnection, types);
               DescribeSObjectResult[] var11 = describeSObjectResults;
               int var12 = describeSObjectResults.length;

               for(int var13 = 0; var13 < var12; ++var13) {
                  DescribeSObjectResult result = var11[var13];
                  Map fieldMap = new LinkedHashMap();
                  Map relationshipMap = new LinkedHashMap();
                  com.sforce.soap.partner.Field[] var17 = result.getFields();
                  int var18 = var17.length;

                  int var19;
                  for(var19 = 0; var19 < var18; ++var19) {
                     com.sforce.soap.partner.Field field = var17[var19];
                     fieldMap.put(field.getName().toLowerCase(), field);
                     String relationshipName = field.getRelationshipName();
                     if (relationshipName != null) {
                        relationshipMap.put(relationshipName.toLowerCase(), field);
                     }
                  }

                  Map childRelationships = new LinkedHashMap();
                  ChildRelationship[] var31 = result.getChildRelationships();
                  var19 = var31.length;

                  for(int var33 = 0; var33 < var19; ++var33) {
                     ChildRelationship child = var31[var33];
                     if (child.getRelationshipName() != null) {
                        childRelationships.put(child.getRelationshipName().toLowerCase(), child.getChildSObject().toLowerCase());
                     }
                  }

                  metadataMap.put(result.getName().toLowerCase(), new ObjectMetadata(fieldMap, relationshipMap, childRelationships));
               }
            }

            if (references != null) {
               Iterator var22 = references.iterator();

               while(true) {
                  List path;
                  do {
                     if (!var22.hasNext()) {
                        continue label99;
                     }

                     path = (List)var22.next();
                  } while(path.isEmpty());

                  Pair top = (Pair)path.get(0);
                  com.sforce.soap.partner.Field field = ((ObjectMetadata)metadataMap.get(top.getLeft())).getFieldFromRelationship((String)top.getRight());
                  Set sobjectNames = metadataMap.keySet();
                  String[] var27 = field.getReferenceTo();
                  int var28 = var27.length;

                  for(int var30 = 0; var30 < var28; ++var30) {
                     String ref = var27[var30];
                     ref = ref.toLowerCase();
                     if (!sobjectNames.contains(ref) && !next.contains(ref)) {
                        next.add(ref);
                     }

                     if (path.size() > 1) {
                        path.set(1, Pair.of(ref, (String)((Pair)path.get(1)).getRight()));
                     }
                  }

                  if (field.isPolymorphicForeignKey()) {
                     next.add("Name");
                  }

                  path.remove(0);
               }
            }
         }

         if (!next.isEmpty()) {
            this.getAllReferences(partnerConnection, metadataMap, references, (String[])next.toArray(new String[0]), depth - 1);
         }

      }
   }

   public boolean queryHasWildcard(String query) {
      Matcher m = WILDCARD_SELECT_PATTERN.matcher(query.toUpperCase());
      return m.matches();
   }

   public String expandWildcard(String query) {
      return query.replaceFirst("\\*", this.expandWildcard());
   }

   public String expandWildcard() {
      StringBuilder fieldsString = new StringBuilder();
      Iterator var2 = this.getFromMetadataCache(this.sobjectType.toLowerCase()).nameToField.values().iterator();

      while(var2.hasNext()) {
         com.sforce.soap.partner.Field field = (com.sforce.soap.partner.Field)var2.next();
         String typeName = field.getType().name();
         if (!"address".equals(typeName) && !"location".equals(typeName)) {
            if (fieldsString.length() > 0) {
               fieldsString.append(',');
            }

            fieldsString.append(field.getName());
         }
      }

      return fieldsString.toString();
   }

   Field createField(Object val, com.sforce.soap.partner.Field sfdcField) throws StageException {
      return this.createField((SoapRecordCreator.XmlType)null, val, DataType.USE_SALESFORCE_TYPE, sfdcField);
   }

   Field createField(SoapRecordCreator.XmlType xmlType, Object val, DataType userSpecifiedType, com.sforce.soap.partner.Field sfdcField) throws StageException {
      String sfdcType = sfdcField.getType().toString();
      if (userSpecifiedType != DataType.USE_SALESFORCE_TYPE) {
         return Field.create(Type.valueOf(userSpecifiedType.getLabel()), val);
      } else if (val instanceof Map) {
         try {
            return JsonUtil.jsonToField(val);
         } catch (IOException var8) {
            throw new StageException(Errors.FORCE_04, new Object[]{"Error parsing data", var8});
         }
      } else if ("anyType".equals(sfdcType)) {
         try {
            return xmlType != null ? this.getField(xmlType, val, userSpecifiedType) : JsonUtil.jsonToField(val);
         } catch (IOException var9) {
            throw new StageException(Errors.FORCE_04, new Object[]{"Error parsing data", var9});
         }
      } else if (BOOLEAN_TYPES.contains(sfdcType)) {
         return Field.create(Type.BOOLEAN, val);
      } else if (BYTE_TYPES.contains(sfdcType)) {
         return Field.create(Type.BYTE, val);
      } else if (INT_TYPES.contains(sfdcType)) {
         if (val != null && val.toString().contains(".")) {
            switch (this.conf.mismatchedTypesOption) {
               case PRESERVE_DATA:
                  return Field.create(Type.DECIMAL, val);
               case TRUNCATE_DATA:
                  val = val.toString().split("\\.")[0];
                  break;
               case ROUND_DATA:
                  val = (new BigDecimal(val.toString())).setScale(sfdcField.getScale(), RoundingMode.HALF_UP).intValueExact();
            }
         }

         return Field.create(Type.INTEGER, val);
      } else if (DECIMAL_TYPES.contains(sfdcType)) {
         return Field.create(Type.DECIMAL, val == null ? null : (new BigDecimal(val.toString())).setScale(sfdcField.getScale(), RoundingMode.HALF_UP));
      } else if (STRING_TYPES.contains(sfdcType)) {
         return Field.create(Type.STRING, val);
      } else if (BINARY_TYPES.contains(sfdcType)) {
         return Field.create(Type.BYTE_ARRAY, Base64.getDecoder().decode((String)val));
      } else if (DATETIME_TYPES.contains(sfdcType)) {
         if (val != null && !(val instanceof String)) {
            throw new StageException(Errors.FORCE_04, new Object[]{"Unexpected type: " + val.getClass().getName()});
         } else {
            String strVal = (String)val;

            try {
               return !StringUtils.isBlank(strVal) ? Field.createDatetime(((DateTimeFormat)this.datetimeFormats.get(sfdcType)).get().parse(strVal)) : Field.create(Type.DATETIME, null);
            } catch (ParseException var10) {
               throw new StageException(Errors.FORCE_04, new Object[]{"Error parsing {}", sfdcType, var10});
            }
         }
      } else {
         throw new StageException(Errors.FORCE_04, new Object[]{"Unexpected type: " + sfdcType});
      }
   }

   void setHeadersOnField(Field field, com.sforce.soap.partner.Field sfdcField) {
      Map headerMap = this.getHeadersForField(sfdcField);
      Iterator var4 = headerMap.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry entry = (Map.Entry)var4.next();
         field.setAttribute((String)entry.getKey(), (String)entry.getValue());
      }

   }

   private Map getHeadersForField(com.sforce.soap.partner.Field sfdcField) {
      Map attributeMap = new HashMap();
      if (sfdcField == null) {
         return attributeMap;
      } else {
         String type = sfdcField.getType().toString();
         attributeMap.put(this.conf.salesforceNsHeaderPrefix + "salesforceType", type);
         if (STRING_TYPES.contains(type)) {
            attributeMap.put(this.conf.salesforceNsHeaderPrefix + "length", Integer.toString(sfdcField.getLength()));
         } else if (!DECIMAL_TYPES.contains(type) && !"currency".equals(type) && !"percent".equals(type)) {
            if (INT_TYPES.contains(type)) {
               attributeMap.put(this.conf.salesforceNsHeaderPrefix + "digits", Integer.toString(sfdcField.getDigits()));
            }
         } else {
            attributeMap.put(this.conf.salesforceNsHeaderPrefix + "precision", Integer.toString(sfdcField.getPrecision()));
            attributeMap.put(this.conf.salesforceNsHeaderPrefix + "scale", Integer.toString(sfdcField.getScale()));
            attributeMap.put("precision", Integer.toString(sfdcField.getPrecision()));
            attributeMap.put("scale", Integer.toString(sfdcField.getScale()));
         }

         return attributeMap;
      }
   }

   public com.sforce.soap.partner.Field getFieldMetadata(String objectType, String fieldName) {
      return this.getFromMetadataCache(objectType.toLowerCase()).getFieldFromName(fieldName.toLowerCase());
   }

   public boolean objectTypeIsCached(String objectType) {
      return this.metadataCache != null && this.getFromMetadataCache(objectType.toLowerCase()) != null;
   }

   public void addObjectTypeToCache(PartnerConnection partnerConnection, String objectType) throws ConnectionException {
      if (this.metadataCache == null) {
         this.metadataCache = new LinkedHashMap();
      }

      this.getAllReferences(partnerConnection, this.metadataCache, null, new String[]{objectType}, 1);
   }

   public String fixOffset(String offsetColumn, String offset) {
      com.sforce.soap.partner.Field sfdcField = this.getFieldMetadata(this.sobjectType, offsetColumn);
      if (DECIMAL_TYPES.contains(sfdcField.getType().toString()) && offset.contains("E")) {
         BigDecimal val = new BigDecimal(offset);
         offset = val.toPlainString();
         if (val.compareTo(MAX_OFFSET_INT) > 0 && !offset.contains(".")) {
            offset = offset + ".0";
         }
      }

      return offset;
   }

   public String prepareQuery(String query, PartnerConnection partnerConnection) {
      String expandedQuery;
      if (this.queryHasWildcard(query)) {
         this.buildMetadataCache(partnerConnection);
         expandedQuery = this.expandWildcard(query);
      } else {
         expandedQuery = query;
         this.buildMetadataCacheFromQuery(partnerConnection, query);
      }

      return expandedQuery;
   }

   private DescribeSObjectResult[] describeSObjects(PartnerConnection partnerConnection, String[] types) {
      DescribeSObjectResult[] describeSObjectResults = null;
      int retries = 0;

      while(describeSObjectResults == null && retries <= 60) {
         try {
            describeSObjectResults = partnerConnection.describeSObjects(types);
            return describeSObjectResults;
         } catch (Exception var6) {
            LOG.warn("Got error while retrieving metadata for object {}. Retrying...", types, var6);
            ThreadUtil.sleep(1000L);
            ++retries;
         }
      }

      throw new StageException(Errors.FORCE_21, types);
   }

   private ObjectMetadata getFromMetadataCache(String object) {
      ObjectMetadata objectMetadata = null;

      for(int retries = 0; (objectMetadata = (ObjectMetadata)this.metadataCache.get(object)) == null && retries <= 600; ++retries) {
         ThreadUtil.sleep(100L);
      }

      return objectMetadata;
   }

   static enum DateTimeFormat {
      DATE("yyyy-MM-dd"),
      TIME("HH:mm:ss"),
      DATE_TIME("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

      private final String template;

      private DateTimeFormat(String template) {
         this.template = template;
      }

      public SimpleDateFormat get() {
         SimpleDateFormat format = new SimpleDateFormat(this.template);
         format.setTimeZone(SobjectRecordCreator.TZ);
         return format;
      }

      // $FF: synthetic method
      private static DateTimeFormat[] $values() {
         return new DateTimeFormat[]{DATE, TIME, DATE_TIME};
      }
   }

   class ObjectMetadata {
      Map nameToField;
      Map relationshipToField;
      Map childRelationships;

      ObjectMetadata(Map fieldMap, Map relationshipMap, Map childRelationships) {
         this.nameToField = fieldMap;
         this.relationshipToField = relationshipMap;
         this.childRelationships = childRelationships;
      }

      com.sforce.soap.partner.Field getFieldFromName(String name) {
         return (com.sforce.soap.partner.Field)this.nameToField.get(name.toLowerCase());
      }

      com.sforce.soap.partner.Field getFieldFromRelationship(String relationshipName) {
         return (com.sforce.soap.partner.Field)this.relationshipToField.get(relationshipName.toLowerCase());
      }

      String getChildSObjectType(String relationshipName) {
         return (String)this.childRelationships.get(relationshipName.toLowerCase());
      }
   }
}
