package com.streamsets.pipeline.stage.destination.influxdb2;

import com.influxdb.LogLevel;
import com.influxdb.client.BucketsApi;
import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.InfluxDBClientFactory;
import com.influxdb.client.OrganizationsApi;
import com.influxdb.client.WriteApi;
import com.influxdb.client.domain.Bucket;
import com.influxdb.client.domain.BucketRetentionRules;
import com.influxdb.client.domain.Organization;
import com.influxdb.exceptions.InfluxException;
import com.influxdb.exceptions.UnauthorizedException;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Influx2Target extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(Influx2Target.class);
   private static final String INFLUX = "INFLUX";
   private final InfluxConfigBean conf;
   private InfluxDBClient client;
   private RecordConverter converter;

   public Influx2Target(InfluxConfigBean conf) {
      this.conf = conf;
   }

   public List init(Stage.Info info, Target.Context context) {
      List issues = super.init(info, context);
      this.client = this.getClient(issues, this.conf);
      if (this.client != null) {
         BucketsApi bucketsApi = this.client.getBucketsApi();
         LOG.debug("Retrieving InfluxDB bucket: {}", this.conf.bucket);
         Bucket bucket = null;

         try {
            bucket = bucketsApi.findBucketByName(this.conf.bucket);
         } catch (UnauthorizedException var7) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue("INFLUX", "token", Errors.INFLUX_07, new Object[0]));
         }

         if (bucket == null && issues.isEmpty()) {
            if (this.conf.autoCreate) {
               this.createInfluxBucket(issues, bucketsApi);
            } else {
               issues.add(((Target.Context)this.getContext()).createConfigIssue("INFLUX", "bucket", Errors.INFLUX_01, new Object[]{this.conf.bucket}));
            }
         }

         this.converter = new GenericRecordConverter(this.conf.fieldMapping);
      }

      return issues;
   }

   private void createInfluxBucket(List issues, BucketsApi bucketsApi) {
      LOG.debug("Trying to create bucket: {}", this.conf.bucket);
      String orgId = "";
      LOG.debug("Trying to retrieve orgId for {}", this.conf.organization);
      OrganizationsApi organizationsApi = this.client.getOrganizationsApi();
      Iterator var5 = organizationsApi.findOrganizations().iterator();

      while(var5.hasNext()) {
         Organization organization = (Organization)var5.next();
         if (organization.getName().equals(this.conf.organization)) {
            LOG.debug("orgId found for {}", this.conf.organization);
            orgId = organization.getId();
         }
      }

      if (!orgId.equals("")) {
         if (this.conf.retentionTime != 0 && this.conf.retentionTime < 3600) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue("INFLUX", "retentionPeriod", Errors.INFLUX_03, new Object[]{this.conf.retentionTime}));
         } else {
            BucketRetentionRules retention = new BucketRetentionRules();
            retention.setEverySeconds(this.conf.retentionTime);
            LOG.debug("Creating bucket {}", this.conf.bucket);
            bucketsApi.createBucket(this.conf.bucket, retention, orgId);
         }
      } else {
         issues.add(((Target.Context)this.getContext()).createConfigIssue("INFLUX", "organization", Errors.INFLUX_02, new Object[]{this.conf.organization}));
      }

   }

   private InfluxDBClient getClient(List issues, InfluxConfigBean conf) {
      try {
         return InfluxDBClientFactory.create(conf.connection.url, conf.connection.token.get().toCharArray(), conf.organization, conf.bucket).setLogLevel(LogLevel.BASIC);
      } catch (InfluxException var4) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue("INFLUX", "url", Errors.INFLUX_08, new Object[0]));
         return null;
      }
   }

   public void write(Batch batch) throws StageException {
      List listOfPoints = new ArrayList();
      Iterator recordIterator = batch.getRecords();

      while(recordIterator.hasNext()) {
         listOfPoints.addAll(this.converter.getPoints((Record)recordIterator.next()));
      }

      WriteApi writeApi = this.client.getWriteApi();

      try {
         writeApi.writePoints(this.conf.bucket, this.conf.organization, listOfPoints);
      } catch (Throwable var8) {
         if (writeApi != null) {
            try {
               writeApi.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }
         }

         throw var8;
      }

      if (writeApi != null) {
         writeApi.close();
      }

   }
}
