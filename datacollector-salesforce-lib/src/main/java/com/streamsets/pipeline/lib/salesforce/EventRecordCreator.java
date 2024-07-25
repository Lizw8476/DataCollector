package com.streamsets.pipeline.lib.salesforce;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.sforce.soap.partner.PartnerConnection;
import com.sforce.ws.ConnectionException;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.avro.Schema;
import org.apache.commons.lang3.tuple.Pair;
import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.client.api.ContentResponse;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class EventRecordCreator extends ForceRecordCreatorImpl {
   private static final Logger LOG = LoggerFactory.getLogger(PlatformEventRecordCreatorLegacy.class);
   private static final String UNEXPECTED_TYPE = "Unexpected type: ";
   private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
   public static final String DEFAULT = "default";
   public static final String TYPE = "type";
   public static final String FIELDS = "fields";
   public static final String STRING = "string";
   private static final String DATETIME = "DateTime";
   private static final String DATE_ONLY = "DateOnly";
   private static final String BIRTHDAY = "Birthday";
   private static final String DUE_DATE = "DueDate";
   private static final char FIELD_SEPARATOR = ':';
   private final DateTimeFormatter datetimeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss[.SSS]X");
   private final DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.of("UTC"));
   private final ForceConfigBean conf;
   private HttpClient httpClient;
   private Cache schemaCache;
   protected Schema schema;
   protected final Stage.Context context;

   public EventRecordCreator(Stage.Context context, ForceConfigBean conf) {
      this.context = context;
      this.conf = conf;
      this.schemaCache = CacheBuilder.newBuilder().maximumSize(10L).build();
   }

   @NotNull
   void createRecordFields(Record record, LinkedHashMap map, Map payload) {
      Iterator var4 = payload.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry entry = (Map.Entry)var4.next();
         String key = (String)entry.getKey();
         Object val = entry.getValue();
         Schema.Field field = this.schema.getField(key);
         map.put(key, this.createField(field.schema(), field.doc(), val));
      }

      record.set(Field.createListMap(map));
   }

   public void init() throws StageException {
      super.init();
      this.startHttpClient();
   }

   public void destroy() {
      this.stopHttpClient();
      super.destroy();
   }

   private void startHttpClient() {
      try {
         this.httpClient = new HttpClient(ForceUtils.makeSslContextFactory(this.conf));
         if (this.conf.connection.useProxy) {
            ForceUtils.setProxy(this.httpClient, this.conf);
         }

         this.httpClient.start();
      } catch (Exception var2) {
         throw new StageException(Errors.FORCE_34, new Object[]{var2});
      }
   }

   private void stopHttpClient() {
      try {
         this.httpClient.stop();
      } catch (Exception var2) {
         LOG.error("Exception stopping HttpClient", var2);
      }

   }

   private void restartHttpClient() {
      this.stopHttpClient();
      this.startHttpClient();
   }

   private Schema getSchemaMetadata(PartnerConnection partnerConnection, String schemaId) throws StageException {
      String json = this.requestSchemaMetadata(partnerConnection, schemaId).getContentAsString();

      try {
         Map expandedSchema = (Map)OBJECT_MAPPER.readValue(json, Object.class);
         List fields1 = (List)expandedSchema.get("fields");
         Map field1 = (Map)fields1.get(0);
         Map type1 = (Map)field1.get("type");
         List fields2 = (List)type1.get("fields");
         Map field2 = (Map)fields2.get(1);
         Map type2 = (Map)field2.get("type");
         this.removeInvalidDefaults(type2);
         return this.getParser().parse(OBJECT_MAPPER.writeValueAsString(type2));
      } catch (IOException var11) {
         throw new StageException(Errors.FORCE_46, new Object[]{schemaId, var11});
      }
   }

   private ContentResponse requestSchemaMetadata(PartnerConnection partnerConnection, String schemaId) throws StageException {
      String soapEndpoint = partnerConnection.getConfig().getServiceEndpoint();
      String restEndpoint = soapEndpoint.substring(0, soapEndpoint.indexOf("services/Soap/"));
      String path = restEndpoint + "/services/data/v43.0/event/eventSchema/" + schemaId + "?payloadFormat=EXPANDED";

      try {
         ContentResponse response = this.performApiRequest(path, partnerConnection.getConfig().getSessionId());
         if (response.getStatus() == 401) {
            LOG.warn("Status 401 trying to get the schema metadata. Renewing token.");
            partnerConnection.getUserInfo();
            response = this.performApiRequest(path, partnerConnection.getConfig().getSessionId());
         }

         if (response.getStatus() != 200) {
            LOG.error(Utils.format("Error retrieving schema metadata. Response status={}", new Object[]{response.getStatus()}));
            throw new StageException(Errors.FORCE_46, new Object[]{schemaId});
         } else {
            return response;
         }
      } catch (TimeoutException | ExecutionException | ConnectionException | InterruptedException var7) {
         throw new StageException(Errors.FORCE_46, new Object[]{schemaId, var7});
      }
   }

   private ContentResponse performApiRequest(String path, String sessionId) throws InterruptedException, TimeoutException, ExecutionException {
      ContentResponse response = null;
      int numAttempts = 0;

      while(response == null) {
         try {
            response = this.httpClient.newRequest(path).header("Authorization", "OAuth " + sessionId).send();
         } catch (TimeoutException | ExecutionException | InterruptedException var6) {
            if (numAttempts++ == 3) {
               throw var6;
            }

            LOG.warn(Utils.format("Trying to recover from exception ({}/3) Restarting connection: {}", new Object[]{numAttempts, var6.getMessage()}));
            Thread.sleep(1000L);
            this.restartHttpClient();
         }
      }

      return response;
   }

   private void removeInvalidDefaults(Map node) {
      if (node.containsKey("default") && "string".equals(node.get("type"))) {
         node.remove("default");
      }

      Iterator var2 = node.entrySet().iterator();

      while(true) {
         while(var2.hasNext()) {
            Map.Entry e = (Map.Entry)var2.next();
            Object val = e.getValue();
            if (val instanceof List) {
               Iterator var5 = ((List)e.getValue()).iterator();

               while(var5.hasNext()) {
                  Object obj = var5.next();
                  if (obj instanceof Map) {
                     this.removeInvalidDefaults((Map)obj);
                  }
               }
            } else if (val instanceof Map) {
               this.removeInvalidDefaults((Map)val);
            }
         }

         return;
      }
   }

   @NotNull
   protected Schema.@NotNull Parser getParser() {
      return new Schema.Parser();
   }

   public Record createRecord(String sourceId, Object source) throws StageException {
      Pair pair = (Pair)source;
      PartnerConnection partnerConnection = (PartnerConnection)pair.getLeft();
      Map data = (Map)pair.getRight();

      try {
         String schemaId = (String)data.get("schema");
         this.schema = (Schema)this.schemaCache.get(schemaId, () -> {
            return this.getSchemaMetadata(partnerConnection, schemaId);
         });
      } catch (ExecutionException var9) {
         throw (StageException)var9.getCause();
      }

      LinkedHashMap map = new LinkedHashMap();
      Map payload = (Map)data.get("payload");
      Record record = this.createRecord(sourceId, map, payload);
      return record;
   }

   abstract @NotNull Record createRecord(String var1, LinkedHashMap var2, Map var3);

   private Field createField(Schema schema, String doc, Object val) throws StageException {
      String fieldType = schema.getType().getName();
      if ("union".equals(fieldType)) {
         Iterator var5 = schema.getTypes().iterator();

         while(var5.hasNext()) {
            Schema s = (Schema)var5.next();
            String t = s.getType().getName();
            if ("record".equals(t)) {
               if (val instanceof Map) {
                  schema = s;
                  fieldType = t;
                  break;
               }
            } else if (!"null".equals(t)) {
               schema = s;
               fieldType = t;
            }
         }
      }

      if ("boolean".equals(fieldType)) {
         return Field.create(Type.BOOLEAN, val);
      } else if ("int".equals(fieldType)) {
         return Field.create(Type.INTEGER, val);
      } else if ("long".equals(fieldType)) {
         return Field.create(Type.LONG, val);
      } else if ("float".equals(fieldType)) {
         return Field.create(Type.FLOAT, val);
      } else if ("double".equals(fieldType)) {
         return Field.create(Type.DOUBLE, val);
      } else if ("bytes".equals(fieldType)) {
         return Field.create(Type.BYTE_ARRAY, Base64.getDecoder().decode((String)val));
      } else if ("enum".equals(fieldType)) {
         return Field.create(Type.STRING, val);
      } else if ("string".equals(fieldType)) {
         if (doc != null) {
            Date date;
            if (this.docFieldContainsValue(doc, "DateTime")) {
               date = val != null ? Date.from(LocalDateTime.parse((String)val, this.datetimeFormat).atZone(ZoneId.of("UTC")).toInstant()) : null;
               return Field.create(Type.DATETIME, date);
            }

            if (this.docFieldContainsValue(doc, "DateOnly") || this.docFieldContainsValue(doc, "Birthday") || this.docFieldContainsValue(doc, "DueDate")) {
               date = val != null ? Date.from(LocalDate.parse((String)val, this.dateFormat).atStartOfDay().atZone(ZoneId.of("UTC")).toInstant()) : null;
               return Field.create(Type.DATE, date);
            }
         }

         return Field.create(Type.STRING, val);
      } else {
         Iterator var13;
         if ("record".equals(fieldType)) {
            Map map = new LinkedHashMap();
            var13 = ((Map)val).entrySet().iterator();

            while(var13.hasNext()) {
               Map.Entry entry = (Map.Entry)var13.next();
               String key = (String)entry.getKey();
               Schema.Field field = schema.getField(key);
               map.put((String)entry.getKey(), this.createField(field.schema(), field.doc(), entry.getValue()));
            }

            return Field.create(Type.MAP, map);
         } else if (!"array".equals(fieldType)) {
            throw new StageException(Errors.FORCE_04, new Object[]{"Unexpected type: " + fieldType});
         } else {
            List list = new ArrayList();
            var13 = ((List)val).iterator();

            while(var13.hasNext()) {
               Object obj = var13.next();
               list.add(this.createField(schema.getElementType(), schema.getElementType().getDoc(), obj));
            }

            return Field.create(Type.LIST, list);
         }
      }
   }

   private boolean docFieldContainsValue(String doc, String value) {
      Pattern pattern = Pattern.compile("\\w+:\\w+:\\w*");
      Matcher matcher = pattern.matcher(doc);
      return matcher.find() ? doc.contains(':' + value + ':') : doc.endsWith(':' + value);
   }
}
