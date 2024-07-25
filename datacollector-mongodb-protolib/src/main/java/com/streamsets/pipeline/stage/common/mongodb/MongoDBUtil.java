package com.streamsets.pipeline.stage.common.mongodb;

import com.google.common.base.Joiner;
import com.mongodb.DBRef;
import com.mongodb.MongoCredential;
import com.mongodb.ServerAddress;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.util.JsonUtil;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bson.BsonTimestamp;
import org.bson.Document;
import org.bson.types.Binary;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;

public final class MongoDBUtil {
   public static final String BSON_TS_TIME_T_FIELD = "timestamp";
   public static final String BSON_TS_ORDINAL_FIELD = "ordinal";
   public static final String ID = "$id";
   public static final String REF = "$ref";
   public static final String DB = "$db";
   private static final Joiner JOINER = Joiner.on("::");

   private MongoDBUtil() {
   }

   public static String getSourceRecordId(String connectionString, String database, String collection, String nextSourceOffset) {
      return JOINER.join(Arrays.asList(connectionString, database, collection, nextSourceOffset));
   }

   public static Map createFieldFromDocument(Document doc) throws IOException {
      Set entrySet = doc.entrySet();
      Map fields = new HashMap(entrySet.size());
      Iterator var3 = entrySet.iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         fields.put((String)entry.getKey(), jsonToField(entry.getValue()));
      }

      return fields;
   }

   private static Field jsonToField(Object object) throws IOException {
      if (object instanceof ObjectId) {
         String objectId = object.toString();
         return JsonUtil.jsonToField(objectId);
      } else if (object instanceof Binary) {
         byte[] data = ((Binary)object).getData();
         return JsonUtil.jsonToField(data);
      } else if (object instanceof Decimal128) {
         return Field.create(Type.DECIMAL, ((Decimal128)object).bigDecimalValue());
      } else if (object instanceof BsonTimestamp) {
         int time = ((BsonTimestamp)object).getTime();
         Date date = new Date((long)time * 1000L);
         Map jsonMap = new LinkedHashMap();
         jsonMap.put("timestamp", date);
         jsonMap.put("ordinal", ((BsonTimestamp)object).getInc());
         return JsonUtil.jsonToField(jsonMap);
      } else {
         Iterator var3;
         if (object instanceof List) {
            List jsonList = (List)object;
            List list = new ArrayList(jsonList.size());
            var3 = jsonList.iterator();

            while(var3.hasNext()) {
               Object element = var3.next();
               list.add(jsonToField(element));
            }

            return Field.create(list);
         } else if (!(object instanceof Map)) {
            if (object instanceof DBRef) {
               Map map = new LinkedHashMap();
               DBRef ref = (DBRef)object;
               map.put("$ref", Field.create(ref.getCollectionName()));
               map.put("$id", Field.create(ref.getId().toString()));
               if (ref.getDatabaseName() != null) {
                  map.put("$db", Field.create(ref.getDatabaseName()));
               }

               return Field.create(map);
            } else {
               return JsonUtil.jsonToField(object);
            }
         } else {
            Map jsonMap = (Map)object;
            Map map = new LinkedHashMap();
            var3 = jsonMap.entrySet().iterator();

            while(var3.hasNext()) {
               Map.Entry entry = (Map.Entry)var3.next();
               map.put((String)entry.getKey(), jsonToField(entry.getValue()));
            }

            return Field.create(map);
         }
      }
   }

   public static List createCredentials(MongoDBConnection connection, String authdb) {
      MongoCredential credential = null;
      List credentials = new ArrayList(1);
      switch (connection.authenticationType) {
         case USER_PASS:
            credential = MongoCredential.createCredential(connection.username.get(), authdb, connection.password.get().toCharArray());
            break;
         case LDAP:
            switch (connection.authenticationMechanism) {
               case PLAIN:
                  credential = MongoCredential.createPlainCredential(connection.username.get(), "$external", connection.password.get().toCharArray());
                  break;
               case DEFAULT:
               default:
                  credential = MongoCredential.createCredential(connection.username.get(), "$external", connection.password.get().toCharArray());
            }
         case NONE:
      }

      if (credential != null) {
         credentials.add(credential);
      }

      return credentials;
   }

   public static List createServerList(Stage.Context context, List hosts, List issues) {
      List servers = new ArrayList();
      Iterator var4 = hosts.iterator();

      while(true) {
         while(var4.hasNext()) {
            String host = (String)var4.next();
            String[] hostport = host.split(":");
            if (hostport.length >= 1 && hostport.length <= 2) {
               try {
                  InetAddress.getByName(hostport[0]);
                  int port = hostport.length == 1 ? 27017 : Integer.parseInt(hostport[1]);
                  servers.add(new ServerAddress(hostport[0], port));
               } catch (UnknownHostException var8) {
                  issues.add(context.createConfigIssue(Groups.MONGODB.name(), "configBean.mongoConfig.connection.connectionString", Errors.MONGODB_09, new Object[]{hostport[0]}));
               } catch (NumberFormatException var9) {
                  issues.add(context.createConfigIssue(Groups.MONGODB.name(), "configBean.mongoConfig.connection.connectionString", Errors.MONGODB_08, new Object[]{hostport[1]}));
               }
            } else {
               issues.add(context.createConfigIssue(Groups.MONGODB.name(), "configBean.mongoConfig.connection.connectionString", Errors.MONGODB_07, new Object[]{host}));
            }
         }

         return servers;
      }
   }
}
