package com.streamsets.pipeline.stage.common.mongodb;

import com.mongodb.MongoClient;
import com.mongodb.MongoClientException;
import com.mongodb.MongoClientOptions;
import com.mongodb.MongoClientURI;
import com.mongodb.MongoException;
import com.mongodb.ReadPreference;
import com.mongodb.ServerAddress;
import com.mongodb.WriteConcern;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import java.io.Closeable;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class MongoDBManager implements Closeable {
   private MongoClient mongoClient = null;

   public MongoDBManager(Stage.Context context, List issues, String connectionString, List credentials, MongoClientOptions.Builder optionBuilder, boolean isSingleMode) {
      MongoClientURI mongoURI;
      try {
         mongoURI = new MongoClientURI(connectionString, optionBuilder);
      } catch (IllegalArgumentException var11) {
         issues.add(context.createConfigIssue(Groups.MONGODB.name(), "configBean.mongoConfig.connection.connectionString", Errors.MONGODB_00, new Object[]{var11.toString()}));
         return;
      }

      List servers = MongoDBUtil.createServerList(context, mongoURI.getHosts(), issues);
      if (issues.isEmpty()) {
         if (credentials.isEmpty()) {
            Optional var10000 = Optional.ofNullable(mongoURI.getCredentials());
            Objects.requireNonNull(credentials);
            var10000.ifPresent(credentials::add);
         }

         try {
            if (isSingleMode) {
               this.mongoClient = new MongoClient((ServerAddress)servers.get(0), credentials, mongoURI.getOptions());
            } else {
               this.mongoClient = new MongoClient(servers, credentials, mongoURI.getOptions());
            }
         } catch (MongoException var10) {
            issues.add(context.createConfigIssue(Groups.MONGODB.name(), "configBean.mongoConfig.connection.connectionString", Errors.MONGODB_01, new Object[]{var10.toString()}));
         }

      }
   }

   public MongoCollection createCollection(Stage.Context context, List issues, ReadPreference readPreference, WriteConcern writeConcern, String database, String collection) {
      if (this.mongoClient == null) {
         throw new StageException(Errors.MONGODB_22, new Object[]{"createCollection"});
      } else {
         MongoDatabase mongoDatabase = null;
         MongoCollection mongoCollection = null;

         try {
            if (readPreference != null) {
               mongoDatabase = this.mongoClient.getDatabase(database).withReadPreference(readPreference);
            } else if (writeConcern != null) {
               mongoDatabase = this.mongoClient.getDatabase(database).withWriteConcern(writeConcern);
            }
         } catch (MongoClientException var11) {
            issues.add(context.createConfigIssue(Groups.MONGODB.name(), "configBean.mongoConfig.database", Errors.MONGODB_02, new Object[]{database, var11.toString()}));
         }

         if (!issues.isEmpty()) {
            return mongoCollection;
         } else {
            try {
               if (readPreference != null) {
                  mongoCollection = mongoDatabase.getCollection(collection).withReadPreference(readPreference);
               } else if (writeConcern != null) {
                  mongoCollection = mongoDatabase.getCollection(collection).withWriteConcern(writeConcern);
               }
            } catch (MongoClientException var10) {
               issues.add(context.createConfigIssue(Groups.MONGODB.name(), "configBean.mongoConfig.collection", Errors.MONGODB_03, new Object[]{collection, var10.toString()}));
            }

            return mongoCollection;
         }
      }
   }

   public void close() throws IOException {
      if (this.mongoClient != null) {
         this.mongoClient.close();
      }

   }
}
