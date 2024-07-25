package com.streamsets.pipeline.stage.origin.mongodb;

import com.mongodb.CursorType;
import com.mongodb.MongoQueryException;
import com.mongodb.WriteConcern;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.common.mongodb.Errors;
import com.streamsets.pipeline.stage.common.mongodb.Groups;
import com.streamsets.pipeline.stage.common.mongodb.MongoDBManager;
import java.util.List;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractMongoDBSource extends BaseSource {
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBSource.class);
   protected final MongoSourceConfigBean configBean;
   protected ErrorRecordHandler errorRecordHandler;
   protected MongoDBManager mongoDBManager;
   protected MongoCollection mongoCollection;
   protected MongoCursor cursor;

   public AbstractMongoDBSource(MongoSourceConfigBean configBean) {
      this.configBean = configBean;
      this.cursor = null;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
      if (!issues.isEmpty()) {
         return issues;
      } else {
         this.mongoDBManager = this.configBean.mongoConfig.getMongoDB(this.getContext(), issues, this.configBean.readPreference.getReadPreference(), null);
         if (!issues.isEmpty()) {
            return issues;
         } else {
            this.mongoCollection = this.mongoDBManager.createCollection(this.getContext(), issues, this.configBean.readPreference.getReadPreference(), null, this.configBean.mongoConfig.database, this.configBean.mongoConfig.collection);
            if (issues.isEmpty()) {
               this.checkCursor(issues);
            }

            return issues;
         }
      }
   }

   public void destroy() {
      IOUtils.closeQuietly(this.cursor);
      IOUtils.closeQuietly(this.mongoDBManager);
      this.cursor = null;
      this.mongoDBManager = null;
      super.destroy();
   }

   private void checkCursor(List issues) {
      if (this.configBean.isCapped) {
         try {
            this.mongoCollection.find().cursorType(CursorType.TailableAwait).limit(1).iterator().close();
         } catch (MongoQueryException var4) {
            LOG.error("Error during Mongo Query in checkCursor: ", var4);
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.MONGODB.name(), "configBean.mongoConfig.collection", Errors.MONGODB_04, new Object[]{this.configBean.mongoConfig.collection, var4.toString()}));
         }
      } else {
         try {
            this.mongoCollection.find().cursorType(CursorType.NonTailable).limit(1).iterator().close();
         } catch (MongoQueryException var3) {
            LOG.error("Error during Mongo Query in checkCursor: ", var3);
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.MONGODB.name(), "configBean.mongoConfig.collection", Errors.MONGODB_06, new Object[]{this.configBean.mongoConfig.collection, var3.toString()}));
         }
      }

   }
}
